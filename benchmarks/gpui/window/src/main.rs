use gpui::{
    AnyWindowHandle, App, AppContext, Application, Bounds, Context, Entity, IntoElement, Render, ScrollHandle,
    Window, WindowBounds, WindowOptions, div, point, prelude::*, px, rgb, size,
};
use gpui_platform_macos::MacPlatform;
use std::{fs, path::{Path, PathBuf}, rc::Rc, time::Instant};

const WIDTH: usize = 384;
const HEIGHT: usize = 240;
const ROWS: usize = 32;
const ROW_HEIGHT: usize = 20;

fn offset(frame: usize) -> usize {
    frame * 2 % (ROWS * ROW_HEIGHT - HEIGHT)
}

fn capture(window: &Window, directory: &Path, index: usize, scroll_offset: usize) {
    let image = window.render_to_image().expect("read back the window's rendered Metal scene");
    let (w, h) = image.dimensions();
    fs::write(directory.join(format!("capture{index}.rgba")), image.as_raw()).unwrap();
    println!("capture {index} {w} {h} {scroll_offset}");
}

struct ScrollingGrid {
    scroll: ScrollHandle,
    frame: usize,
    warmup: usize,
    samples: usize,
    previous: Option<Instant>,
    durations: Vec<u128>,
    capture_dir: PathBuf,
    started: bool,
}

impl ScrollingGrid {
    fn schedule(view: Entity<Self>, window: &Window) {
        window.on_next_frame(move |window, cx| {
            let now = Instant::now();
            view.update(cx, |state, cx| state.tick(now, window, cx));
        });
    }

    fn tick(&mut self, now: Instant, window: &mut Window, cx: &mut Context<Self>) {
        let end = self.warmup + self.samples;
        if self.frame > self.warmup && self.frame <= end {
            self.durations.push(now.duration_since(self.previous.unwrap()).as_nanos());
        }
        self.previous = Some(now);
        if self.frame > end {
            let index = self.frame - end - 1;
            capture(window, &self.capture_dir, index, offset(self.frame - 1));
            if index == 1 {
                println!("renderer GPUI macOS Metal");
                println!("active {}", window.is_window_active());
                println!("refresh_ns {}", window.refresh_interval(cx).map(|i| i.as_nanos()).unwrap_or(0));
                for ns in &self.durations { println!("sample_ns {ns}"); }
                cx.quit();
                return;
            }
        }
        self.scroll.set_offset(point(px(0.0), -px(offset(self.frame) as f32)));
        self.frame += 1;
        cx.notify();
        Self::schedule(cx.entity(), window);
    }
}

impl Render for ScrollingGrid {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        if !self.started {
            self.started = true;
            Self::schedule(cx.entity(), window);
        }
        let mut grid = div().id("viewport").size_full().flex().flex_col()
            .overflow_y_scroll().track_scroll(&self.scroll);
        for row in 0..ROWS {
            let mut strip = div().flex().flex_row().flex_none().w_full().h(px(ROW_HEIGHT as f32));
            for col in 0..16 {
                let width = if col % 2 == 0 { 23.0 } else { 25.0 };
                let color = if (row + col) % 2 == 0 { 0xe04030 } else { 0x2060c0 };
                strip = strip.child(div().flex_none().w(px(width)).h_full().bg(rgb(color)));
            }
            grid = grid.child(strip);
        }
        grid
    }
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    assert!(args.len() == 3 || args.len() == 4 && args[3] == "--verify-only");
    let verify_only = args.len() == 4;
    let warmup = args[0].parse().unwrap();
    let samples = args[1].parse().unwrap();
    let capture_dir = PathBuf::from(&args[2]);
    let output_directory = capture_dir.clone();
    let scroll = ScrollHandle::new();
    let view_scroll = scroll.clone();
    Application::with_platform(Rc::new(MacPlatform::new(false))).run(move |cx: &mut App| {
        let bounds = Bounds::new(point(px(100.0), px(100.0)), size(px(WIDTH as f32), px(HEIGHT as f32)));
        let opening = cx.open_window(WindowOptions {
            window_bounds: Some(WindowBounds::Windowed(bounds)),
            is_resizable: false,
            ..Default::default()
        }, move |_, cx| cx.new(|_| ScrollingGrid {
            scroll: view_scroll, frame: 0, warmup, samples, previous: None,
            durations: Vec::with_capacity(samples), capture_dir, started: verify_only,
        }));
        cx.spawn(async move |app| {
            let handle = match opening.await {
                Ok(handle) => AnyWindowHandle::from(handle),
                Err(error) => {
                    eprintln!("Could not open GPUI window: {error:#}");
                    app.update(|cx| cx.quit());
                    return;
                }
            };
            if verify_only {
                handle.update(app, |_, window, cx| {
                    for index in 0..2 {
                        let position = offset(warmup + samples + index);
                        scroll.set_offset(point(px(0.0), -px(position as f32)));
                        window.refresh();
                        window.draw(cx).clear(cx);
                        capture(window, &output_directory, index, position);
                    }
                    println!("renderer GPUI macOS Metal");
                    cx.quit();
                }).unwrap();
                return;
            }
            app.background_executor().timer(std::time::Duration::from_secs(20 + (warmup + samples) as u64 / 5)).await;
            app.update(|cx| {
                eprintln!("Native frame callbacks did not finish: {}", cx.debug_state()["windows"]);
                cx.quit();
            });
        }).detach();
        cx.activate(true);
    });
}
