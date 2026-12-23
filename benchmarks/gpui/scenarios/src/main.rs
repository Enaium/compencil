use gpui::{
    AnyWindowHandle, App, AppContext, Application, Bounds, Corners, Rgba, Render, UniformListScrollHandle,
    Window, WindowBounds, WindowOptions, canvas, div, fill, point, prelude::*, px, rgb, size, uniform_list,
};
use gpui_platform_macos::MacPlatform;
use std::{cell::Cell, rc::Rc, time::Instant};

const WIDTH: f32 = 1280.0;
const HEIGHT: f32 = 800.0;
const SEED: u32 = 42;
const BACKGROUND: u32 = 0x14181f;
const CARD: u32 = 0x252c38;
const CARD_ALT: u32 = 0x2a3342;
const CARD_BORDER: u32 = 0x465264;
const TEXT_PRIMARY: u32 = 0xe6edf3;
const TEXT_SECONDARY: u32 = 0x9dacbe;
const CARD_COLUMNS: usize = 16;
const CARD_ROWS: usize = 10;
const EFFECT_COLUMNS: usize = 10;
const EFFECT_ROWS: usize = 8;
const TEXT_COLUMNS: usize = 4;
const TEXT_ROWS: usize = 20;
const SHAPE_COUNT: usize = 3000;
const LAZY_COUNT: usize = 10_000;
const LAZY_ROW_HEIGHT: f32 = 48.0;

#[derive(Clone, Copy, PartialEq, Eq)]
enum ScenarioKind {
    Layout,
    Effects,
    Text,
    Shapes,
    Lazy,
}

impl ScenarioKind {
    fn parse(value: &str) -> Self {
        match value {
            "layout" => Self::Layout,
            "effects" => Self::Effects,
            "text" => Self::Text,
            "shapes" => Self::Shapes,
            "lazy" => Self::Lazy,
            other => panic!("Unknown scenario: {other}"),
        }
    }

    fn name(self) -> &'static str {
        match self {
            Self::Layout => "layout",
            Self::Effects => "effects",
            Self::Text => "text",
            Self::Shapes => "shapes",
            Self::Lazy => "lazy",
        }
    }

    fn count(self) -> usize {
        match self {
            Self::Layout => CARD_COLUMNS * CARD_ROWS,
            Self::Effects => EFFECT_COLUMNS * EFFECT_ROWS,
            Self::Text => TEXT_COLUMNS * TEXT_ROWS,
            Self::Shapes => SHAPE_COUNT,
            Self::Lazy => LAZY_COUNT,
        }
    }
}

struct Lcg {
    state: u32,
}

impl Lcg {
    fn new(seed: u32) -> Self {
        Self { state: seed }
    }

    fn next(&mut self) -> u32 {
        self.state = self.state.wrapping_mul(1_664_525).wrapping_add(1_013_904_223);
        self.state
    }

    fn next_f32(&mut self) -> f32 {
        ((self.next() >> 8) & 0x00ff_ffff) as f32 / 16_777_216.0
    }
}

fn card_color(index: usize) -> Rgba {
    rgb(if index % 2 == 0 { CARD } else { CARD_ALT })
}

fn accent_color(index: usize) -> Rgba {
    rgb(match index % 3 {
        0 => 0x4ea1ff,
        1 => 0xf5a623,
        _ => 0x55d187,
    })
}

struct Shape {
    base_x: f32,
    base_y: f32,
    speed_x: f32,
    speed_y: f32,
    side: f32,
    color: Rgba,
    corner: f32,
    circle: bool,
}

fn create_shapes() -> Vec<Shape> {
    (0..SHAPE_COUNT)
        .map(|index| {
            let mut random = Lcg::new(SEED.wrapping_add((index as u32).wrapping_mul(31)));
            let side = 8.0 + random.next_f32() * 40.0;
            let base_x = random.next_f32() * (WIDTH - side);
            let base_y = random.next_f32() * (HEIGHT - side);
            let speed_x = (random.next_f32() * 2.0 - 1.0) * 180.0;
            let speed_y = (random.next_f32() * 2.0 - 1.0) * 180.0;
            let color = random.next();
            let corner = 4.0 + random.next_f32() * 12.0;
            Shape {
                base_x,
                base_y,
                speed_x,
                speed_y,
                side,
                color: rgb(color & 0x00ff_ffff),
                corner,
                circle: index % 4 == 0,
            }
        })
        .collect()
}

struct ScenarioApp {
    kind: ScenarioKind,
    phase: Rc<Cell<u32>>,
    shapes: Rc<Vec<Shape>>,
    scroll_handle: UniformListScrollHandle,
    renders: Rc<Cell<u32>>,
}

fn dashboard_card(index: usize, phase: u32) -> gpui::Div {
    let header_width = if (index + phase as usize) % 2 == 0 { 40.0 } else { 28.0 };
    div()
        .w(px(72.0))
        .h(px(64.0))
        .p(px(6.0))
        .flex()
        .flex_col()
        .gap(px(6.0))
        .rounded(px(8.0))
        .bg(card_color(index))
        .border_1()
        .border_color(rgb(CARD_BORDER))
        .child(
            div()
                .w(px(header_width))
                .h(px(8.0))
                .rounded(px(4.0))
                .bg(accent_color(index)),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(4.0))
                .child(div().w(px(20.0)).h(px(10.0)).rounded(px(5.0)).bg(rgb(0x4ea1ff)))
                .child(div().w(px(18.0)).h(px(10.0)).rounded(px(5.0)).bg(rgb(0x55d187))),
        )
}

fn render_layout(phase: u32) -> gpui::Div {
    let mut root = div()
        .p(px(8.0))
        .flex()
        .flex_col()
        .gap(px(4.0));
    for row in 0..CARD_ROWS {
        let mut row_div = div().flex().flex_row().gap(px(4.0));
        for column in 0..CARD_COLUMNS {
            row_div = row_div.child(dashboard_card(row * CARD_COLUMNS + column, phase));
        }
        root = root.child(row_div);
    }
    root
}

fn effect_card(index: usize, phase: u32) -> gpui::Div {
    let header_width = if (index + phase as usize) % 2 == 0 { 52.0 } else { 36.0 };
    let opacity = if (index + phase as usize) % 5 == 0 { 0.9 } else { 1.0 };
    div()
        .w(px(112.0))
        .h(px(72.0))
        .p(px(8.0))
        .flex()
        .flex_col()
        .gap(px(6.0))
        .rounded(px(12.0))
        .bg(card_color(index))
        .border_1()
        .border_color(rgb(CARD_BORDER))
        .shadow_md()
        .opacity(opacity)
        .child(
            div()
                .w(px(header_width))
                .h(px(8.0))
                .rounded(px(4.0))
                .bg(accent_color(index)),
        )
        .child(
            div()
                .flex()
                .flex_row()
                .gap(px(4.0))
                .child(div().w(px(24.0)).h(px(10.0)).rounded(px(5.0)).bg(accent_color(index + 1)))
                .child(div().w(px(16.0)).h(px(10.0)).rounded(px(5.0)).bg(accent_color(index + 2))),
        )
}

fn render_effects(phase: u32) -> gpui::Div {
    let mut root = div()
        .p(px(12.0))
        .flex()
        .flex_col()
        .gap(px(8.0));
    for row in 0..EFFECT_ROWS {
        let mut row_div = div().flex().flex_row().gap(px(8.0));
        for column in 0..EFFECT_COLUMNS {
            row_div = row_div.child(effect_card(row * EFFECT_COLUMNS + column, phase));
        }
        root = root.child(row_div);
    }
    root
}

fn text_cell(index: usize, phase: u32) -> gpui::Div {
    div()
        .w(px(320.0))
        .h(px(40.0))
        .p(px(4.0))
        .flex()
        .flex_col()
        .child(
            div()
                .text_sm()
                .text_color(rgb(TEXT_PRIMARY))
                .child(format!("Item {index} - phase {phase}")),
        )
        .child(
            div()
                .text_xs()
                .text_color(rgb(TEXT_SECONDARY))
                .child(format!("Secondary row {index}")),
        )
}

fn render_text(phase: u32) -> gpui::Div {
    let mut root = div().flex().flex_col();
    for row in 0..TEXT_ROWS {
        let mut row_div = div().flex().flex_row();
        for column in 0..TEXT_COLUMNS {
            row_div = row_div.child(text_cell(row * TEXT_COLUMNS + column, phase));
        }
        root = root.child(row_div);
    }
    root
}

fn render_shapes(phase: Rc<Cell<u32>>, shapes: Rc<Vec<Shape>>) -> gpui::Canvas<()> {
    canvas(
        move |_, _, _| {},
        move |_, _, window, _| {
            let seconds = phase.get() as f32 / 60.0;
            for shape in shapes.iter() {
                let travel_x = WIDTH - shape.side;
                let travel_y = HEIGHT - shape.side;
                let x = ((shape.base_x + shape.speed_x * seconds) % travel_x + travel_x) % travel_x;
                let y = ((shape.base_y + shape.speed_y * seconds) % travel_y + travel_y) % travel_y;
                let radius = if shape.circle { shape.side / 2.0 } else { shape.corner };
                let bounds = Bounds::new(point(px(x), px(y)), size(px(shape.side), px(shape.side)));
                window.paint_quad(fill(bounds, shape.color).corner_radii(Corners::all(px(radius))));
            }
        },
    )
    .size_full()
}

impl Render for ScenarioApp {
    fn render(&mut self, _window: &mut Window, _cx: &mut Context<Self>) -> impl IntoElement {
        self.renders.set(self.renders.get().saturating_add(1));
        let phase = self.phase.get();
        let inner: gpui::AnyElement = match self.kind {
            ScenarioKind::Layout => render_layout(phase).into_any_element(),
            ScenarioKind::Effects => render_effects(phase).into_any_element(),
            ScenarioKind::Text => render_text(phase).into_any_element(),
            ScenarioKind::Shapes => render_shapes(self.phase.clone(), self.shapes.clone()).into_any_element(),
            ScenarioKind::Lazy => {
                let scroll_handle = self.scroll_handle.clone();
                uniform_list(
                    "rows",
                    LAZY_COUNT,
                    move |range, _window, _cx| {
                        range
                            .map(|index| {
                                div()
                                    .w_full()
                                    .h(px(LAZY_ROW_HEIGHT))
                                    .p(px(4.0))
                                    .child(
                                        div()
                                            .w_full()
                                            .h_full()
                                            .flex()
                                            .flex_row()
                                            .items_center()
                                            .gap(px(8.0))
                                            .px(px(12.0))
                                            .rounded(px(8.0))
                                            .bg(card_color(index))
                                            .border_1()
                                            .border_color(rgb(CARD_BORDER))
                                            .child(
                                                div()
                                                    .w(px(72.0))
                                                    .h(px(8.0))
                                                    .rounded(px(4.0))
                                                    .bg(accent_color(index)),
                                            )
                                            .child(
                                                div()
                                                    .text_sm()
                                                    .text_color(rgb(TEXT_PRIMARY))
                                                    .child(format!("Row {index}")),
                                            ),
                                    )
                            })
                            .collect()
                    },
                )
                .track_scroll(&scroll_handle)
                .size_full()
                .into_any_element()
            }
        };
        div().size_full().bg(rgb(BACKGROUND)).child(inner)
    }
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    assert!(
        args.len() == 3,
        "Usage: compencil-gpui-scenarios <layout|effects|text|shapes|lazy> <warmup> <samples>"
    );
    let kind = ScenarioKind::parse(&args[0]);
    let warmup: usize = args[1].parse().expect("invalid warmup");
    let samples: usize = args[2].parse().expect("invalid samples");
    assert!(samples > 0 && LAZY_COUNT > 0);

    let phase = Rc::new(Cell::new(0u32));
    let shapes = Rc::new(create_shapes());
    let scroll_handle = UniformListScrollHandle::new();
    let renders = Rc::new(Cell::new(0u32));
    let view_phase = phase.clone();
    let view_shapes = shapes.clone();
    let view_scroll = scroll_handle.clone();
    let view_renders = renders.clone();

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
                cx.new(|_| ScenarioApp {
                    kind,
                    phase: view_phase,
                    shapes: view_shapes,
                    scroll_handle: view_scroll,
                    renders: view_renders,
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
            let window_handle = AnyWindowHandle::from(handle);
            app.update(|cx| {
                cx.update_window(window_handle, move |_, window, cx| {
                    let mut frames = Vec::with_capacity(samples);
                    let mut updates = Vec::with_capacity(samples);
                    let mut draws = Vec::with_capacity(samples);
                    for frame in 0..(warmup + samples) {
                        let start = Instant::now();
                        let update_start = Instant::now();
                        phase.set(frame as u32);
                        if kind == ScenarioKind::Lazy {
                            let offset = ((frame * 4) as f32) % ((LAZY_COUNT as f32 * LAZY_ROW_HEIGHT) - HEIGHT);
                            scroll_handle
                                .0
                                .borrow_mut()
                                .base_handle
                                .set_offset(point(px(0.0), -px(offset)));
                        }
                        let update = update_start.elapsed().as_nanos();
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
                    if kind == ScenarioKind::Lazy {
                        let offset = scroll_handle.0.borrow().base_handle.offset().y.to_f64();
                        assert!(offset < -0.5, "GPUI lazy scenario did not advance its scroll position: {offset}");
                    }
                    let image = window.render_to_image().expect("GPUI readback failed");
                    let (framebuffer_width, framebuffer_height) = image.dimensions();
                    std::hint::black_box(image);
                    println!(
                        "configuration scenario {} {} {} {} {}",
                        kind.name(),
                        kind.count(),
                        WIDTH as u32,
                        HEIGHT as u32,
                        SEED
                    );
                    println!("renderer GPUI macOS Metal");
                    println!("framebuffer {framebuffer_width} {framebuffer_height}");
                    println!("refresh_ns 0");
                    println!("renders {}", renders.get());
                    for index in 0..frames.len() {
                        println!("frame_ns {}", frames[index]);
                        println!("update_ns {}", updates[index]);
                        println!("draw_ns {}", draws[index]);
                    }
                    cx.quit();
                })
                .unwrap();
            });
        })
        .detach();
        cx.activate(true);
    });
}
