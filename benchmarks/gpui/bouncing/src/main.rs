use gpui::{
    AnyWindowHandle, App, AppContext, Application, Bounds, Context, Entity, IntoElement, Render, Rgba, Window,
    WindowBounds, WindowOptions, canvas, div, fill, point, prelude::*, px, rgb, size,
};
use gpui_platform_macos::MacPlatform;
use std::{
    cell::{Cell, RefCell},
    rc::Rc,
    time::{Duration, Instant},
};

const DEFAULT_COUNT: usize = 5000;
const WIDTH: f32 = 1280.0;
const HEIGHT: f32 = 800.0;
const SEED: u32 = 42;
const BACKGROUND: u32 = 0x1e1e1e;

/// The same 32-bit LCG used by the Compencil benchmark.
struct Lcg {
    state: u32,
}

impl Lcg {
    fn next(&mut self) -> u32 {
        self.state = self.state.wrapping_mul(1_664_525).wrapping_add(1_013_904_223);
        self.state
    }

    fn next_f32(&mut self) -> f32 {
        ((self.next() >> 8) & 0x00ff_ffff) as f32 / 16_777_216.0
    }
}

struct Square {
    x: f32,
    y: f32,
    vx: f32,
    vy: f32,
    side: f32,
    color: Rgba,
}

struct Scene {
    squares: Vec<Square>,
}

impl Scene {
    fn new(count: usize) -> Self {
        let mut random = Lcg { state: SEED };
        let mut squares = Vec::with_capacity(count);
        for _ in 0..count {
            let side = 8.0 + random.next_f32() * 64.0;
            let x = random.next_f32() * (WIDTH - side);
            let y = random.next_f32() * (HEIGHT - side);
            let vx = (random.next_f32() * 2.0 - 1.0) * 360.0;
            let vy = (random.next_f32() * 2.0 - 1.0) * 360.0;
            let color = random.next() & 0x00ff_ffff;
            squares.push(Square {
                x,
                y,
                vx,
                vy,
                side,
                color: rgb(color),
            });
        }
        Self { squares }
    }

    fn update(&mut self, delta: f32) {
        let step = delta.clamp(0.0, 0.05);
        for square in &mut self.squares {
            let mut x = square.x + square.vx * step;
            if x < 0.0 {
                x = 0.0;
                square.vx = -square.vx;
            } else if x > WIDTH - square.side {
                x = WIDTH - square.side;
                square.vx = -square.vx;
            }
            square.x = x;

            let mut y = square.y + square.vy * step;
            if y < 0.0 {
                y = 0.0;
                square.vy = -square.vy;
            } else if y > HEIGHT - square.side {
                y = HEIGHT - square.side;
                square.vy = -square.vy;
            }
            square.y = y;
        }
    }
}

#[derive(Default)]
struct Metrics {
    intervals: Vec<u128>,
    updates: Vec<u128>,
    paints: Vec<u128>,
}

struct BouncingSquares {
    count: usize,
    scene: Rc<RefCell<Scene>>,
    metrics: Rc<RefCell<Metrics>>,
    paint_frame: Rc<Cell<i32>>,
    frame: usize,
    warmup: usize,
    samples: usize,
    previous: Option<Instant>,
    started: bool,
    manual: bool,
}

impl BouncingSquares {
    fn schedule(view: Entity<Self>, window: &Window) {
        window.on_next_frame(move |window, cx| {
            let now = Instant::now();
            view.update(cx, |state, cx| state.tick(now, window, cx));
        });
    }

    fn tick(&mut self, now: Instant, window: &mut Window, cx: &mut Context<Self>) {
        let end = self.warmup + self.samples;
        if self.frame > self.warmup && self.frame <= end {
            if let Some(previous) = self.previous {
                self.metrics.borrow_mut().intervals.push(now.duration_since(previous).as_nanos());
            }
        }
        let delta = self.previous.map(|p| now.duration_since(p).as_secs_f32()).unwrap_or(0.0);
        self.previous = Some(now);

        if self.frame > end {
            let metrics = self.metrics.borrow();
            println!("configuration {} {} {} {}", self.count, WIDTH as u32, HEIGHT as u32, SEED);
            println!("renderer GPUI macOS Metal");
            println!(
                "refresh_ns {}",
                window.refresh_interval(cx).map(|v| v.as_nanos()).unwrap_or(0)
            );
            for index in 0..self.samples {
                println!("sample_ns {}", metrics.intervals[index]);
                println!("update_ns {}", metrics.updates[index]);
                println!("paint_ns {}", metrics.paints[index]);
            }
            cx.quit();
            return;
        }

        let start = Instant::now();
        self.scene.borrow_mut().update(delta);
        let update = start.elapsed().as_nanos();
        if self.frame >= self.warmup && self.frame < end {
            self.metrics.borrow_mut().updates.push(update);
            self.paint_frame.set(self.frame as i32);
        } else {
            self.paint_frame.set(-1);
        }

        self.frame += 1;
        cx.notify();
        if !self.manual {
            Self::schedule(cx.entity(), window);
        }
    }
}

impl Render for BouncingSquares {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        if !self.started {
            self.started = true;
            if !self.manual {
                Self::schedule(cx.entity(), window);
            }
        }
        let scene = self.scene.clone();
        let metrics = self.metrics.clone();
        let paint_frame = self.paint_frame.clone();
        div()
            .size_full()
            .bg(rgb(BACKGROUND))
            .child(
                canvas(
                    move |_, _, _| {},
                    move |_, _, window, _| {
                        let record = paint_frame.replace(-1) >= 0;
                        let start = Instant::now();
                        for square in &scene.borrow().squares {
                            let bounds = Bounds::new(
                                point(px(square.x), px(square.y)),
                                size(px(square.side), px(square.side)),
                            );
                            window.paint_quad(fill(bounds, square.color));
                        }
                        if record {
                            metrics.borrow_mut().paints.push(start.elapsed().as_nanos());
                        }
                    },
                )
                .size_full(),
            )
    }
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    let mut positional = Vec::new();
    let mut manual = false;
    let mut count = DEFAULT_COUNT;
    let mut index = 0;
    while index < args.len() {
        match args[index].as_str() {
            "--manual" => manual = true,
            "--count" => {
                index += 1;
                count = args[index].parse().expect("invalid --count value");
            }
            value => positional.push(value.to_string()),
        }
        index += 1;
    }
    assert!(
        positional.len() == 2 && count > 0,
        "Usage: compencil-gpui-bouncing <warmup> <samples> [--manual] [--count <n>]"
    );
    let warmup: usize = positional[0].parse().unwrap();
    let samples: usize = positional[1].parse().unwrap();
    let scene = Rc::new(RefCell::new(Scene::new(count)));
    let metrics = Rc::new(RefCell::new(Metrics::default()));
    let paint_frame = Rc::new(Cell::new(-1));
    let manual_scene = scene.clone();
    let manual_paint_frame = paint_frame.clone();
    let manual_metrics = metrics.clone();
    Application::with_platform(Rc::new(MacPlatform::new(false))).run(move |cx: &mut App| {
        let bounds = Bounds::new(
            point(px(100.0), px(100.0)),
            size(px(WIDTH), px(HEIGHT)),
        );
        let opening = cx.open_window(
            WindowOptions {
                window_bounds: Some(WindowBounds::Windowed(bounds)),
                is_resizable: false,
                ..Default::default()
            },
            move |_, cx| {
                cx.new(|_| BouncingSquares {
                    count,
                    scene,
                    metrics,
                    paint_frame,
                    frame: 0,
                    warmup,
                    samples,
                    previous: None,
                    started: false,
                    manual,
                })
            },
        );
        cx.spawn(async move |app| {
            let handle = match opening.await {
                Ok(handle) => handle,
                Err(error) => {
                    eprintln!("Could not open GPUI window: {error:#}");
                    app.update(|cx| cx.quit());
                    return;
                }
            };
            if manual {
                let window_handle = AnyWindowHandle::from(handle);
                app.update(|cx| {
                    cx.update_window(window_handle, move |_, window, cx| {
                        let mut frames = Vec::with_capacity(samples);
                        let total = warmup + samples;
                        let mut updates = Vec::with_capacity(samples);
                        let mut draws = Vec::with_capacity(samples);
                        for frame in 0..total {
                            let start = Instant::now();
                            let update_start = Instant::now();
                            manual_scene.borrow_mut().update(1.0 / 60.0);
                            let update = update_start.elapsed().as_nanos();
                            manual_paint_frame.set(if frame >= warmup { frame as i32 } else { -1 });
                            window.refresh();
                            let draw_start = Instant::now();
                            window.draw(cx).clear(cx);
                            let draw = draw_start.elapsed().as_nanos();
                            if frame >= warmup {
                                frames.push(start.elapsed().as_nanos());
                                updates.push(update);
                                draws.push(draw);
                            }
                        }
                        // One readback after the measured frames waits for submitted GPU work.
                        let image = window.render_to_image().expect("offscreen GPUI readback");
                        std::hint::black_box(image);
                        println!("configuration {} {} {} {}", count, WIDTH as u32, HEIGHT as u32, SEED);
                        println!("renderer GPUI macOS Metal");
                        println!("refresh_ns 0");
                        for index in 0..frames.len() {
                            println!("frame_ns {}", frames[index]);
                            println!("update_ns {}", updates[index]);
                            println!("draw_ns {}", draws[index]);
                        }
                        println!("paints {}", manual_metrics.borrow().paints.len());
                        cx.quit();
                    })
                    .unwrap();
                });
                return;
            }
            let _handle = handle;
            app.background_executor()
                .timer(Duration::from_secs(30 + (warmup + samples) as u64 / 3))
                .await;
            app.update(|cx| {
                eprintln!("GPUI animation callbacks did not finish");
                cx.quit();
            });
        })
        .detach();
        cx.activate(true);
    });
}
