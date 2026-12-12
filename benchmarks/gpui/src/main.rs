use gpui::{
    AnyWindowHandle, AppContext, AvailableSpace, Context, Div, Hsla, IntoElement, ParentElement,
    Render, Styled, TestAppContext, Window, canvas, div, px, rgb, size,
};
use std::{cell::Cell, rc::Rc, time::Instant};

#[derive(Clone, Copy)]
struct Grid {
    columns: usize,
    rows: usize,
    tile_width: usize,
    tile_height: usize,
}

impl Grid {
    fn width(self) -> usize {
        self.columns * self.tile_width
    }
    fn height(self) -> usize {
        self.rows * self.tile_height
    }

    fn column_width(self, column: usize, phase: usize) -> usize {
        if (column + phase) % 2 == 0 {
            self.tile_width - 1
        } else {
            self.tile_width + 1
        }
    }

    fn color(row: usize, column: usize) -> Hsla {
        rgb(if (row + column) % 2 == 0 {
            0xe04030
        } else {
            0x2060c0
        })
        .into()
    }

    fn element(self, phase: usize) -> Div {
        let mut grid = div()
            .flex()
            .flex_col()
            .w(px(self.width() as f32))
            .h(px(self.height() as f32));
        for row in 0..self.rows {
            let mut strip = div()
                .flex()
                .flex_row()
                .w_full()
                .h(px(self.tile_height as f32));
            for column in 0..self.columns {
                strip = strip.child(
                    div()
                        .w(px(self.column_width(column, phase) as f32))
                        .h(px(self.tile_height as f32))
                        .bg(Self::color(row, column)),
                );
            }
            grid = grid.child(strip);
        }
        grid
    }

    fn verify(self, window: &Window, phase: usize) {
        assert_eq!(window.scale_factor(), 1.0);
        let mut tiles = window.painted_quads();
        // The headless window can also paint a background. Identify tiles by their two fill colors.
        tiles.retain(|q| {
            q.background
                .as_solid()
                .is_some_and(|c| c == Self::color(0, 0) || c == Self::color(0, 1))
        });
        tiles.sort_by(|a, b| {
            a.bounds
                .origin
                .y
                .0
                .total_cmp(&b.bounds.origin.y.0)
                .then(a.bounds.origin.x.0.total_cmp(&b.bounds.origin.x.0))
        });
        assert_eq!(tiles.len(), self.rows * self.columns);
        for row in 0..self.rows {
            let mut x = 0;
            for column in 0..self.columns {
                let tile = &tiles[row * self.columns + column];
                let width = self.column_width(column, phase);
                assert_eq!(
                    (tile.bounds.origin.x.0, tile.bounds.origin.y.0),
                    (x as f32, (row * self.tile_height) as f32)
                );
                assert_eq!(
                    (tile.bounds.size.width.0, tile.bounds.size.height.0),
                    (width as f32, self.tile_height as f32)
                );
                assert_eq!(tile.background.as_solid(), Some(Self::color(row, column)));
                x += width;
            }
        }
    }
}

struct Bench {
    grid: Grid,
    phase: Rc<Cell<usize>>,
    elapsed: Rc<Cell<Option<u128>>>,
}

impl Render for Bench {
    fn render(&mut self, _: &mut Window, _: &mut Context<Self>) -> impl IntoElement {
        let grid = self.grid;
        let phase = self.phase.get();
        let elapsed = self.elapsed.clone();
        canvas(
            move |bounds, window, cx| {
                let mut tree = grid.element(phase).into_any_element();
                let space = size(
                    AvailableSpace::Definite(bounds.size.width),
                    AvailableSpace::Definite(bounds.size.height),
                );
                let start = Instant::now();
                let measured = tree.layout_as_root(space, window, cx);
                let duration = start.elapsed().as_nanos();
                elapsed.set(Some(duration));
                assert_eq!(measured, bounds.size);
                tree.prepaint_at(bounds.origin, window, cx);
                tree
            },
            |_, mut tree, window, cx| tree.paint(window, cx),
        )
        .size_full()
    }
}

fn main() {
    let args: Vec<usize> = std::env::args()
        .skip(1)
        .map(|a| a.parse().unwrap())
        .collect();
    let &[columns, rows, tile_width, tile_height, warmup, samples] = args.as_slice() else {
        panic!("expected columns rows tile_width tile_height warmup samples");
    };
    assert!(
        columns > 0
            && columns % 2 == 0
            && rows > 0
            && tile_width > 1
            && tile_height > 0
            && samples > 0
    );
    let grid = Grid {
        columns,
        rows,
        tile_width,
        tile_height,
    };
    let phase = Rc::new(Cell::new(0));
    let elapsed = Rc::new(Cell::new(None));
    let mut cx = TestAppContext::single();
    let window = cx.open_window(
        size(px(grid.width() as f32), px(grid.height() as f32)),
        |_, _| Bench {
            grid,
            phase: phase.clone(),
            elapsed: elapsed.clone(),
        },
    );
    let handle: AnyWindowHandle = window.into();
    cx.simulate_window_scale_factor_change(handle, 1.0);
    for iteration in 0..warmup + samples {
        phase.set(iteration % 2);
        let duration = cx
            .update_window(handle, |_, window, cx| {
                window.refresh();
                elapsed.set(None);
                window.draw(cx).clear(cx);
                let duration = elapsed
                    .take()
                    .expect("the requested frame must lay out a fresh tree");
                grid.verify(window, phase.get());
                duration
            })
            .unwrap();
        if iteration >= warmup {
            println!("sample_ns {duration}");
        }
    }
    cx.quit();
}
