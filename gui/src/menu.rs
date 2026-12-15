use crate::{
    app::UiState,
    layout::PanelState,
    settings::{Lang, SettingDef, Store, Value},
    theme::{Palette, Shell, palette},
    widgets,
};
use egui::{Align2, Color32, FontId, Pos2, Rect, Sense, Stroke, StrokeKind, TextEdit, Ui};

const FATALITY_SIDEBAR: f32 = 148.0;
const HEADER_H: f32 = 42.0;
const FOOTER_H: f32 = 28.0;

struct Category {
    en: &'static str,
    zh: &'static str,
    groups: &'static [&'static str],
}

const CATEGORIES: [Category; 4] = [
    Category {
        en: "Visuals",
        zh: "视觉",
        groups: &["Rendering", "Appearance"],
    },
    Category {
        en: "Modules",
        zh: "模块",
        groups: &["HUD", "World"],
    },
    Category {
        en: "Input",
        zh: "输入",
        groups: &["Input", "Movement"],
    },
    Category {
        en: "Profile",
        zh: "档案",
        groups: &["Profile"],
    },
];

fn bold(size: f32) -> FontId {
    FontId::new(size, egui::FontFamily::Name("bold".into()))
}

pub fn draw(ui: &mut Ui, store: &mut Store, state: &mut UiState) {
    let palette = palette(state.shell);
    let rect = ui.max_rect();
    if !state.transparent {
        ui.painter().rect_filled(rect, 0, palette.base);
    }
    match state.shell {
        Shell::Fatality => fatality(ui, store, state, palette, rect),
        Shell::Dropdown => dropdown(ui, store, state, palette, rect),
    }
}

fn category_label(store: &Store, category: &Category) -> &'static str {
    match store.lang() {
        Lang::En => category.en,
        Lang::Zh => category.zh,
    }
}

fn group_label(store: &Store, group: &'static str) -> &'static str {
    match store.lang() {
        Lang::En => group,
        Lang::Zh => store
            .defs()
            .iter()
            .find(|def| def.group_en == group)
            .map(|def| def.group_zh)
            .unwrap_or(group),
    }
}

fn matches(def: &SettingDef, query: &str) -> bool {
    def.id.to_lowercase().contains(query)
        || def.name_en.to_lowercase().contains(query)
        || def.name_zh.to_lowercase().contains(query)
        || def.group_en.to_lowercase().contains(query)
        || def.group_zh.to_lowercase().contains(query)
}

fn visible_groups(
    store: &Store,
    category: usize,
    query: &str,
) -> Vec<(&'static str, Vec<SettingDef>)> {
    let mut out = Vec::new();
    let search = !query.is_empty();
    if search {
        for cat in &CATEGORIES {
            collect_groups(store, cat.groups, Some(query), &mut out);
        }
    } else if let Some(cat) = CATEGORIES.get(category) {
        collect_groups(store, cat.groups, None, &mut out);
    }
    out
}

fn collect_groups(
    store: &Store,
    groups: &[&'static str],
    query: Option<&str>,
    out: &mut Vec<(&'static str, Vec<SettingDef>)>,
) {
    for group in groups {
        let defs: Vec<SettingDef> = store
            .defs()
            .iter()
            .filter(|def| def.group_en == *group)
            .filter(|def| query.is_none_or(|q| matches(def, q)))
            .cloned()
            .collect();
        if !defs.is_empty() {
            out.push((*group, defs));
        }
    }
}

fn child(ui: &mut Ui, rect: Rect, id: &str, add: impl FnOnce(&mut Ui)) {
    ui.scope_builder(egui::UiBuilder::new().max_rect(rect).id_salt(id), |ui| {
        ui.set_clip_rect(rect.intersect(ui.clip_rect()));
        add(ui);
    });
}

fn column(ui: &mut Ui, width: f32, add: impl FnOnce(&mut Ui)) {
    ui.allocate_ui_with_layout(
        egui::vec2(width, 0.0),
        egui::Layout::top_down(egui::Align::Min),
        |ui| {
            ui.set_width(width);
            ui.spacing_mut().item_spacing = egui::vec2(6.0, 3.0);
            add(ui);
        },
    );
}

fn fatality(ui: &mut Ui, store: &mut Store, state: &mut UiState, palette: Palette, rect: Rect) {
    if state.category >= CATEGORIES.len() {
        state.category = 0;
    }
    top_bar_fatality(ui, store, state, palette, rect);
    let footer = Rect::from_min_max(egui::pos2(rect.left(), rect.bottom() - FOOTER_H), rect.max);
    let body = Rect::from_min_max(
        egui::pos2(rect.left(), rect.top() + HEADER_H),
        egui::pos2(rect.right(), footer.top()),
    );
    let query = state.search.trim().to_lowercase();
    let groups = visible_groups(store, state.category, &query);
    let sidebar_defs: Vec<SettingDef> = groups
        .iter()
        .flat_map(|(_, defs)| defs.iter().cloned())
        .collect();
    sidebar(ui, store, state, palette, body, &sidebar_defs);
    let main_rect = Rect::from_min_max(
        egui::pos2(rect.left() + FATALITY_SIDEBAR, body.top()),
        egui::pos2(rect.right(), body.bottom()),
    );
    let content = main_rect.shrink2(egui::vec2(14.0, 14.0));
    let search_text = state.search.clone();
    child(ui, content, "fatality-main", |ui| {
        egui::ScrollArea::vertical()
            .id_salt(if query.is_empty() {
                "fatality-scroll"
            } else {
                "fatality-search-scroll"
            })
            .auto_shrink([false, false])
            .show(ui, |ui| {
                let width = ui.available_width();
                let gap = 12.0;
                if !query.is_empty() {
                    if groups.is_empty() {
                        empty_search(ui, store, &search_text, palette);
                    } else {
                        let columns = if width >= 720.0 { 3 } else { 2 };
                        let col_w = ((width - gap * (columns - 1) as f32) / columns as f32)
                            .max(180.0)
                            .floor();
                        ui.horizontal_top(|ui| {
                            ui.spacing_mut().item_spacing = egui::vec2(gap, gap);
                            for col in 0..columns {
                                column(ui, col_w, |ui| {
                                    for (index, (group, defs)) in groups.iter().enumerate() {
                                        if index % columns == col {
                                            group_card(ui, store, state, palette, group, defs);
                                        }
                                    }
                                });
                            }
                        });
                    }
                } else if width >= 720.0 {
                    let col_w = ((width - gap * 2.0) / 3.0).floor();
                    ui.horizontal_top(|ui| {
                        ui.spacing_mut().item_spacing = egui::vec2(gap, gap);
                        column(ui, col_w, |ui| {
                            if let Some((group, defs)) = groups.first() {
                                group_card(ui, store, state, palette, group, defs);
                            }
                        });
                        column(ui, col_w, |ui| {
                            preview_card(ui, store, state, palette);
                        });
                        column(ui, col_w, |ui| {
                            for (group, defs) in groups.iter().skip(1) {
                                group_card(ui, store, state, palette, group, defs);
                            }
                        });
                    });
                } else {
                    let col_w = ((width - gap) / 2.0).max(180.0).floor();
                    ui.horizontal_top(|ui| {
                        ui.spacing_mut().item_spacing = egui::vec2(gap, gap);
                        column(ui, col_w, |ui| {
                            if let Some((group, defs)) = groups.first() {
                                group_card(ui, store, state, palette, group, defs);
                            }
                        });
                        column(ui, col_w, |ui| {
                            for (group, defs) in groups.iter().skip(1) {
                                group_card(ui, store, state, palette, group, defs);
                            }
                        });
                    });
                    ui.add_space(gap);
                    preview_card(ui, store, state, palette);
                }
            });
    });
    paint_footer(ui, store, state, palette, footer);
}

fn top_bar_fatality(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    rect: Rect,
) {
    let top = Rect::from_min_size(rect.min, egui::vec2(rect.width(), HEADER_H));
    if !state.transparent {
        ui.painter().rect_filled(top, 0, palette.base);
    }
    ui.painter().line_segment(
        [
            egui::pos2(top.left(), top.bottom() - 0.5),
            egui::pos2(top.right(), top.bottom() - 0.5),
        ],
        Stroke::new(1.0_f32, palette.surface),
    );
    ui.painter().text(
        egui::pos2(top.left() + 16.0, top.center().y),
        Align2::LEFT_CENTER,
        "NOCTURNE",
        bold(14.5),
        palette.text,
    );

    let controls_w = 132.0;
    let show_version = top.width() >= 900.0;
    let tabs_left = top.left() + FATALITY_SIDEBAR + 8.0;
    let tabs_right = top.right() - 14.0 - controls_w - if show_version { 118.0 } else { 0.0 };
    let tab_w = ((tabs_right - tabs_left) / CATEGORIES.len().max(1) as f32).clamp(64.0, 96.0);
    for (index, category) in CATEGORIES.iter().enumerate() {
        let tab = Rect::from_min_size(
            egui::pos2(tabs_left + tab_w * index as f32, top.top() + 6.0),
            egui::vec2(tab_w, HEADER_H - 12.0),
        );
        let response = ui.interact(
            tab,
            ui.make_persistent_id(("fatality-tab", index)),
            Sense::click(),
        );
        if response.clicked() {
            state.category = index;
            state.search.clear();
            state.selected_item = None;
            state.ui_dirty = true;
        }
        let active = state.category == index;
        let hover =
            ui.ctx()
                .animate_bool_with_time(response.id.with("hover"), response.hovered(), 0.12);
        if hover > 0.001 && !active {
            ui.painter()
                .rect_filled(tab, 3, palette.base.lerp_to_gamma(palette.surface, hover));
        }
        let color = if active {
            palette.text
        } else {
            palette.text_dim.lerp_to_gamma(palette.text, hover * 0.6)
        };
        let icon_center = egui::pos2(tab.left() + 13.0, tab.center().y);
        tab_icon(
            ui.painter(),
            icon_center,
            index,
            if active {
                palette.accent
            } else {
                palette.text_muted.lerp_to_gamma(palette.text_dim, hover)
            },
        );
        let label = category_label(store, category);
        let label = if store.lang() == Lang::En {
            label.to_uppercase()
        } else {
            label.to_string()
        };
        ui.painter().text(
            egui::pos2(tab.left() + 24.0, tab.center().y),
            Align2::LEFT_CENTER,
            label,
            if active {
                bold(11.0)
            } else {
                FontId::proportional(11.0)
            },
            color,
        );
    }

    let mut right = top.right() - 14.0;
    if show_version {
        ui.painter().text(
            egui::pos2(right, top.center().y),
            Align2::RIGHT_CENTER,
            "RasterRenderer 1.0.0",
            FontId::proportional(9.5),
            palette.text_muted,
        );
        right -= 118.0;
    }
    let shell_rect = Rect::from_min_size(
        egui::pos2(right - 74.0, top.center().y - 11.0),
        egui::vec2(74.0, 22.0),
    );
    if pill_button(
        ui,
        shell_rect,
        "DarkClient",
        palette,
        false,
        ("fatality-shell", 0),
    ) {
        state.shell = Shell::Dropdown;
        state.slider_drag = None;
        state.ui_dirty = true;
        ui.ctx().request_repaint();
    }
    right -= 82.0;
    let lang_label = match store.lang() {
        Lang::En => "EN",
        Lang::Zh => "中文",
    };
    let lang_rect = Rect::from_min_size(
        egui::pos2(right - 36.0, top.center().y - 11.0),
        egui::vec2(36.0, 22.0),
    );
    if pill_button(
        ui,
        lang_rect,
        lang_label,
        palette,
        false,
        ("fatality-lang", 0),
    ) {
        store.set_lang(match store.lang() {
            Lang::En => Lang::Zh,
            Lang::Zh => Lang::En,
        });
    }
}

fn tab_icon(painter: &egui::Painter, center: Pos2, index: usize, color: Color32) {
    let stroke = Stroke::new(1.3_f32, color);
    match index % 4 {
        0 => {
            painter.circle_stroke(center, 3.2, stroke);
            painter.circle_filled(center, 1.1, color);
        }
        1 => {
            let rect = Rect::from_center_size(center, egui::vec2(6.0, 6.0));
            painter.rect_stroke(rect, 1, stroke, StrokeKind::Inside);
        }
        2 => {
            painter.line_segment(
                [
                    center + egui::vec2(0.0, -3.5),
                    center + egui::vec2(3.5, 0.0),
                ],
                stroke,
            );
            painter.line_segment(
                [center + egui::vec2(3.5, 0.0), center + egui::vec2(0.0, 3.5)],
                stroke,
            );
            painter.line_segment(
                [
                    center + egui::vec2(0.0, 3.5),
                    center + egui::vec2(-3.5, 0.0),
                ],
                stroke,
            );
            painter.line_segment(
                [
                    center + egui::vec2(-3.5, 0.0),
                    center + egui::vec2(0.0, -3.5),
                ],
                stroke,
            );
        }
        _ => {
            painter.line_segment(
                [
                    center + egui::vec2(-3.5, 3.0),
                    center + egui::vec2(0.0, -3.2),
                ],
                stroke,
            );
            painter.line_segment(
                [
                    center + egui::vec2(0.0, -3.2),
                    center + egui::vec2(3.5, 3.0),
                ],
                stroke,
            );
        }
    }
}

fn pill_button(
    ui: &mut Ui,
    rect: Rect,
    label: &str,
    palette: Palette,
    filled: bool,
    id: impl std::hash::Hash,
) -> bool {
    let response = ui.interact(rect, ui.make_persistent_id(id), Sense::click());
    let hover =
        ui.ctx()
            .animate_bool_with_time(response.id.with("hover"), response.hovered(), 0.12);
    let fill = if filled {
        palette.surface.lerp_to_gamma(palette.surface_hover, hover)
    } else {
        Color32::TRANSPARENT.lerp_to_gamma(palette.surface_hover, hover)
    };
    if fill != Color32::TRANSPARENT {
        ui.painter().rect_filled(rect, 3, fill);
    }
    if hover > 0.02 {
        ui.painter().rect_stroke(
            rect,
            3,
            Stroke::new(
                1.0_f32,
                Color32::TRANSPARENT.lerp_to_gamma(palette.accent_dim, hover),
            ),
            StrokeKind::Inside,
        );
    }
    ui.painter().text(
        rect.center(),
        Align2::CENTER_CENTER,
        label,
        FontId::proportional(9.5),
        palette.text_dim.lerp_to_gamma(palette.text, hover),
    );
    response.clicked()
}

fn sidebar(
    ui: &mut Ui,
    store: &Store,
    state: &mut UiState,
    palette: Palette,
    body: Rect,
    defs: &[SettingDef],
) {
    let side = Rect::from_min_max(
        body.min,
        egui::pos2(body.left() + FATALITY_SIDEBAR, body.bottom()),
    );
    if !state.transparent {
        ui.painter().rect_filled(side, 0, palette.base);
    }
    ui.painter().line_segment(
        [
            egui::pos2(side.right(), side.top()),
            egui::pos2(side.right(), side.bottom()),
        ],
        Stroke::new(1.0_f32, Color32::from_rgb(0x20, 0x20, 0x20)),
    );
    let inner = Rect::from_min_max(
        egui::pos2(side.left() + 4.0, side.top() + 10.0),
        egui::pos2(side.right() - 4.0, side.bottom() - 8.0),
    );
    child(ui, inner, "fatality-side-list", |ui| {
        egui::ScrollArea::vertical()
            .id_salt("fatality-side-scroll")
            .auto_shrink([false, false])
            .show(ui, |ui| {
                for def in defs {
                    let (item, response) = ui.allocate_exact_size(
                        egui::vec2(ui.available_width(), 25.0),
                        Sense::click(),
                    );
                    if response.clicked() {
                        state.selected_item = Some(def.id);
                    }
                    let active = state.selected_item == Some(def.id);
                    let hover = ui.ctx().animate_bool_with_time(
                        response.id.with("hover"),
                        response.hovered(),
                        0.12,
                    );
                    if active {
                        ui.painter().rect_filled(item, 2, palette.surface);
                    } else if hover > 0.001 {
                        ui.painter().rect_filled(
                            item,
                            2,
                            palette.base.lerp_to_gamma(palette.surface_hover, hover),
                        );
                    }
                    if active {
                        ui.painter().rect_filled(
                            Rect::from_min_size(
                                egui::pos2(item.left() + 2.0, item.top() + 5.0),
                                egui::vec2(2.0, 15.0),
                            ),
                            1,
                            palette.accent,
                        );
                    }
                    ui.painter().text(
                        egui::pos2(item.left() + 14.0, item.center().y),
                        Align2::LEFT_CENTER,
                        store.title(def),
                        if active {
                            bold(11.5)
                        } else {
                            FontId::proportional(11.5)
                        },
                        if active {
                            palette.text
                        } else {
                            palette.text_dim.lerp_to_gamma(palette.text, hover * 0.6)
                        },
                    );
                }
            });
    });
}

fn empty_search(ui: &mut Ui, store: &Store, query: &str, palette: Palette) {
    ui.allocate_ui_with_layout(
        egui::vec2(ui.available_width(), 240.0),
        egui::Layout::top_down(egui::Align::Center),
        |ui| {
            ui.add_space(78.0);
            ui.label(
                egui::RichText::new(match store.lang() {
                    Lang::En => format!("No settings match “{query}”"),
                    Lang::Zh => format!("没有匹配“{query}”的设置"),
                })
                .size(12.5)
                .color(palette.text_dim),
            );
            ui.add_space(4.0);
            ui.label(
                egui::RichText::new(match store.lang() {
                    Lang::En => "Clear the search to restore the index.",
                    Lang::Zh => "清空搜索以恢复索引。",
                })
                .size(10.0)
                .color(palette.text_muted),
            );
        },
    );
}

fn group_card(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    group: &'static str,
    defs: &[SettingDef],
) {
    egui::Frame::new()
        .fill(palette.surface)
        .corner_radius(palette.inner)
        .stroke(Stroke::new(1.0_f32, palette.border))
        .inner_margin(egui::Margin::symmetric(10, 8))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            ui.label(
                egui::RichText::new(group_label(store, group))
                    .font(bold(12.5))
                    .color(palette.text),
            );
            ui.add_space(5.0);
            for def in defs {
                widgets::setting_row(ui, store, state, def, palette, false);
            }
        });
    ui.add_space(12.0);
}

fn preview_card(ui: &mut Ui, store: &mut Store, state: &mut UiState, palette: Palette) {
    let names = matches!(store.get("names"), Some(Value::Bool(true)));
    let scale = match store.get("nameScale") {
        Some(Value::Int(value)) => (*value as f32 / 100.0).clamp(0.5, 2.0),
        _ => 1.0,
    };
    let accent_argb = match store.get("accent") {
        Some(Value::Color(value)) => *value,
        _ => 0xFFFF_615A,
    };
    let [a, r, g, b] = accent_argb.to_be_bytes();
    let accent = Color32::from_rgba_unmultiplied(r, g, b, a);
    let style = match store.get("frameStyle") {
        Some(Value::Int(value)) => *value,
        _ => 0,
    };
    let parts = match store.get("frameParts") {
        Some(Value::Multi(value)) => *value,
        _ => 1,
    };
    let mut reset_preview = false;
    egui::Frame::new()
        .fill(palette.surface)
        .corner_radius(palette.inner)
        .stroke(Stroke::new(1.0_f32, palette.border))
        .inner_margin(egui::Margin::symmetric(10, 8))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            let width = ui.available_width();
            let title = store.lang().pick("Preview", "预览");
            let (title_rect, _) = ui.allocate_exact_size(egui::vec2(width, 22.0), Sense::hover());
            ui.painter().text(
                egui::pos2(title_rect.left(), title_rect.center().y),
                Align2::LEFT_CENTER,
                title,
                bold(12.5),
                palette.text,
            );
            let (rect, _) = ui.allocate_exact_size(egui::vec2(width, 250.0), Sense::hover());
            let painter = ui.painter_at(rect);
            let center = rect.center();
            let head = egui::pos2(center.x, rect.top() + 86.0);
            let stroke = Stroke::new(1.6_f32, palette.text_muted);
            painter.circle_stroke(head, 8.5, stroke);
            let shoulder_y = rect.top() + 118.0;
            let mut points = Vec::new();
            points.push(egui::pos2(center.x - 23.0, shoulder_y + 36.0));
            points.push(egui::pos2(center.x - 21.0, shoulder_y + 12.0));
            points.push(egui::pos2(center.x - 11.0, shoulder_y + 1.0));
            points.push(egui::pos2(center.x, shoulder_y - 2.0));
            points.push(egui::pos2(center.x + 11.0, shoulder_y + 1.0));
            points.push(egui::pos2(center.x + 21.0, shoulder_y + 12.0));
            points.push(egui::pos2(center.x + 23.0, shoulder_y + 36.0));
            painter.add(egui::Shape::line(points, stroke));

            let figure = Rect::from_min_max(
                egui::pos2(center.x - 30.0, rect.top() + 70.0),
                egui::pos2(center.x + 30.0, rect.top() + 160.0),
            );
            if parts & 0b010 != 0 {
                painter.rect_filled(
                    figure.translate(egui::vec2(3.0, 3.0)),
                    2,
                    Color32::from_black_alpha(90),
                );
            }
            if parts & 0b100 != 0 {
                painter.rect_filled(
                    figure.expand(3.0),
                    4,
                    Color32::from_rgba_unmultiplied(r, g, b, 45),
                );
            }
            if parts & 0b001 != 0 {
                match style {
                    1 => {
                        let top_left = Stroke::new(1.5_f32, accent);
                        let bottom_right = Stroke::new(1.5_f32, palette.accent_dim);
                        painter.line_segment([figure.left_top(), figure.right_top()], top_left);
                        painter.line_segment([figure.left_top(), figure.left_bottom()], top_left);
                        painter.line_segment(
                            [figure.right_top(), figure.right_bottom()],
                            bottom_right,
                        );
                        painter.line_segment(
                            [figure.left_bottom(), figure.right_bottom()],
                            bottom_right,
                        );
                    }
                    2 => {
                        painter.rect_stroke(
                            figure,
                            2,
                            Stroke::new(1.0_f32, palette.accent_dim),
                            StrokeKind::Inside,
                        );
                    }
                    _ => {
                        painter.rect_stroke(
                            figure,
                            2,
                            Stroke::new(1.5_f32, accent),
                            StrokeKind::Inside,
                        );
                    }
                }
            }
            if names {
                let sample = store.lang().pick("PreviewPlayer", "样例角色");
                painter.text(
                    egui::pos2(center.x, rect.top() + 43.0),
                    Align2::CENTER_CENTER,
                    sample,
                    bold(8.5 * scale),
                    accent,
                );
            }
            painter.text(
                egui::pos2(center.x, rect.top() + 184.0),
                Align2::CENTER_CENTER,
                store.lang().pick("Sample preview", "样例预览"),
                FontId::proportional(11.0),
                palette.text_dim,
            );
            painter.text(
                egui::pos2(center.x, rect.top() + 203.0),
                Align2::CENTER_CENTER,
                store.lang().pick("No game connected", "未连接游戏"),
                FontId::proportional(9.5),
                palette.text_muted,
            );
            let names_color = if names {
                palette.text_dim
            } else {
                palette.text_muted
            };
            let frame_color = if parts != 0 {
                palette.text_dim
            } else {
                palette.text_muted
            };
            painter.text(
                egui::pos2(rect.left() + 4.0, rect.bottom() - 10.0),
                Align2::LEFT_CENTER,
                if store.lang() == Lang::Zh {
                    "• 名称"
                } else {
                    "• Name tags"
                },
                FontId::proportional(9.0),
                names_color,
            );
            painter.text(
                egui::pos2(
                    rect.left() + if store.lang() == Lang::Zh { 54.0 } else { 78.0 },
                    rect.bottom() - 10.0,
                ),
                Align2::LEFT_CENTER,
                if store.lang() == Lang::Zh {
                    "• 边框"
                } else {
                    "• Frame"
                },
                FontId::proportional(9.0),
                frame_color,
            );
            let reset_rect = Rect::from_min_size(
                egui::pos2(rect.right() - 62.0, rect.bottom() - 21.0),
                egui::vec2(62.0, 18.0),
            );
            let response = ui.interact(
                reset_rect,
                ui.make_persistent_id("preview-reset"),
                Sense::click(),
            );
            let hover = ui.ctx().animate_bool_with_time(
                response.id.with("hover"),
                response.hovered(),
                0.10,
            );
            if hover > 0.001 {
                painter.rect_filled(
                    reset_rect,
                    3,
                    palette.surface.lerp_to_gamma(palette.surface_hover, hover),
                );
            }
            painter.text(
                reset_rect.center(),
                Align2::CENTER_CENTER,
                store.lang().pick("Reset preview", "还原预览"),
                FontId::proportional(8.5),
                palette.text_muted.lerp_to_gamma(palette.accent, hover),
            );
            reset_preview = response.clicked();
        });
    if reset_preview {
        state.color_open = None;
        for id in ["names", "nameScale", "frameStyle", "frameParts", "accent"] {
            let default = store.def(id).map(|def| def.default.clone());
            if let Some(value) = default
                && let Err(error) = store.set(id, value)
            {
                store.set_error(id, Some(error));
            }
        }
    }
}

fn paint_footer(ui: &mut Ui, store: &Store, state: &mut UiState, palette: Palette, footer: Rect) {
    let painter = ui.painter().clone();
    if !state.transparent {
        painter.rect_filled(footer, 0, palette.base);
    }
    painter.line_segment(
        [
            egui::pos2(footer.left(), footer.top() + 0.5),
            egui::pos2(footer.right(), footer.top() + 0.5),
        ],
        Stroke::new(1.0_f32, palette.surface),
    );
    let center_y = footer.center().y;
    let icon_stroke = Stroke::new(1.1_f32, palette.text_muted);
    let icon = egui::pos2(footer.left() + 18.0, center_y);
    painter.circle_stroke(icon, 3.2, icon_stroke);
    painter.line_segment(
        [icon + egui::vec2(2.3, 2.3), icon + egui::vec2(4.8, 4.8)],
        icon_stroke,
    );
    let search_w = (footer.width() * 0.28).clamp(170.0, 260.0);
    let search_rect = Rect::from_min_size(
        egui::pos2(footer.left() + 30.0, center_y - 10.0),
        egui::vec2(search_w, 20.0),
    );
    let search_id = egui::Id::new("fatality-search");
    let lang = store.lang();
    let response = ui
        .scope_builder(
            egui::UiBuilder::new()
                .max_rect(search_rect)
                .layout(egui::Layout::left_to_right(egui::Align::Center))
                .id_salt("fatality-search-ui"),
            |ui| {
                ui.add(
                    TextEdit::singleline(&mut state.search)
                        .id(search_id)
                        .font(FontId::proportional(10.5))
                        .margin(egui::Margin::symmetric(4, 2))
                        .frame(false)
                        .hint_text(match lang {
                            Lang::En => "Search settings…",
                            Lang::Zh => "搜索设置…",
                        })
                        .text_color(palette.text)
                        .desired_width(search_w - 24.0),
                )
            },
        )
        .inner;
    if response.changed() {
        state.selected_item = None;
    }
    if response.has_focus() {
        state.text_focus = Some("search");
    } else if state.text_focus == Some("search") {
        state.text_focus = None;
    }
    if !state.search.is_empty() {
        let clear = Rect::from_min_size(
            egui::pos2(search_rect.right() - 20.0, search_rect.top() + 2.0),
            egui::vec2(18.0, 16.0),
        );
        let clear_response = ui.interact(
            clear,
            ui.make_persistent_id("fatality-search-clear"),
            Sense::click(),
        );
        painter.text(
            clear.center(),
            Align2::CENTER_CENTER,
            "×",
            FontId::proportional(12.0),
            if clear_response.hovered() {
                palette.text
            } else {
                palette.text_muted
            },
        );
        if clear_response.clicked() {
            state.search.clear();
            state.selected_item = None;
        }
    }
    if footer.width() >= 900.0 {
        let overlay_key = match store.get("secondKey") {
            Some(Value::Key(Some(chord))) => chord.name(),
            _ => "Right Shift".into(),
        };
        let hint = match lang {
            Lang::En => format!("F6 module   ·   {overlay_key} overlay"),
            Lang::Zh => format!("F6 模块   ·   {overlay_key} 覆盖"),
        };
        painter.text(
            egui::pos2(search_rect.right() + 18.0, center_y),
            Align2::LEFT_CENTER,
            hint,
            FontId::proportional(9.0),
            palette.text_muted,
        );
    }
    painter.text(
        egui::pos2(footer.right() - 14.0, center_y),
        Align2::RIGHT_CENTER,
        &state.status,
        FontId::proportional(9.0),
        state.status_color,
    );
}

const DROPDOWN_PANEL_W: f32 = 168.0;

fn dropdown(ui: &mut Ui, store: &mut Store, state: &mut UiState, palette: Palette, rect: Rect) {
    if !state.transparent {
        ui.painter().rect_filled(rect, 0, palette.base);
    }
    let header_h = 52.0;
    let footer_h = FOOTER_H;
    dropdown_header(ui, store, state, palette, rect, header_h);
    let footer = Rect::from_min_max(egui::pos2(rect.left(), rect.bottom() - footer_h), rect.max);
    let panel_area = Rect::from_min_max(
        egui::pos2(rect.left(), rect.top() + header_h + 18.0),
        egui::pos2(rect.right(), footer.top()),
    );
    let query = state.search.trim().to_lowercase();
    let groups = all_groups(store);
    ensure_dropdown_layout(state, &groups, rect);
    let cols = (((rect.width() - 40.0 + 14.0) / (DROPDOWN_PANEL_W + 14.0)).floor() as usize).max(1);
    let rows = (groups.len() as f32 / cols as f32).ceil().max(1.0);
    let max_y = (rect.height() - FOOTER_H - 30.0).max(70.0);
    let row_step = if rows > 1.0 {
        ((max_y - 70.0) / (rows - 1.0)).clamp(80.0, 300.0)
    } else {
        300.0
    };
    let row_cap = (row_step - 30.0 - 3.0 - 4.0 - 6.0).clamp(60.0, 230.0);
    let mut canvas_h = panel_area.height();
    for (name, panel) in &state.panels {
        if !groups.contains(&name.as_str()) {
            continue;
        }
        let y = panel.y.clamp(70.0, max_y);
        let open = !query.is_empty() || !panel.collapsed;
        let available = (panel_area.bottom() - (rect.top() + y) - 37.0).clamp(60.0, 230.0);
        let height = 30.0
            + if open {
                3.0 + available.min(row_cap) + 4.0
            } else {
                0.0
            };
        canvas_h = canvas_h.max(y + height - 70.0);
    }
    let mut visible: Vec<(&'static str, Vec<SettingDef>)> = Vec::new();
    for group in &groups {
        let defs: Vec<SettingDef> = group_defs(store, group)
            .into_iter()
            .filter(|def| query.is_empty() || matches(def, &query))
            .collect();
        if !defs.is_empty() {
            visible.push((*group, defs));
        }
    }
    child(ui, panel_area, "dropdown-panels", |ui| {
        if !query.is_empty() && visible.is_empty() {
            empty_search(ui, store, &state.search, palette);
            return;
        }
        let mut order: Vec<&'static str> = Vec::new();
        for name in &state.panel_order {
            if let Some(group) = groups.iter().find(|group| **group == name.as_str())
                && !order.contains(group)
            {
                order.push(*group);
            }
        }
        for group in &groups {
            if !order.contains(group) {
                order.push(*group);
            }
        }
        egui::ScrollArea::vertical()
            .id_salt("dropdown-canvas-scroll")
            .auto_shrink([false, false])
            .show(ui, |ui| {
                ui.set_min_size(egui::vec2(panel_area.width(), canvas_h));
                let origin = ui.max_rect().min;
                for group in order {
                    let Some((_, defs)) = visible.iter().find(|(name, _)| *name == group) else {
                        continue;
                    };
                    dropdown_panel(
                        ui,
                        store,
                        state,
                        palette,
                        group,
                        defs,
                        rect,
                        panel_area,
                        origin,
                        row_cap,
                        !query.is_empty(),
                    );
                }
            });
    });
    paint_footer(ui, store, state, palette, footer);
}

fn ensure_dropdown_layout(state: &mut UiState, groups: &[&'static str], rect: Rect) {
    let mut changed = false;
    let cols = (((rect.width() - 40.0 + 14.0) / (DROPDOWN_PANEL_W + 14.0)).floor() as usize).max(1);
    let rows = (groups.len() as f32 / cols as f32).ceil().max(1.0);
    let start_y = 70.0;
    let max_y = (rect.height() - FOOTER_H - 30.0).max(start_y);
    let row_step = if rows > 1.0 {
        ((max_y - start_y) / (rows - 1.0)).clamp(80.0, 300.0)
    } else {
        300.0
    };
    for (index, group) in groups.iter().enumerate() {
        if !state.panels.contains_key(*group) {
            let col = index % cols;
            let row = index / cols;
            let x = 20.0 + col as f32 * (DROPDOWN_PANEL_W + 14.0);
            let y = (start_y + row as f32 * row_step).min(max_y);
            state.panels.insert(
                (*group).to_string(),
                PanelState {
                    x,
                    y,
                    collapsed: false,
                },
            );
            changed = true;
        }
        if !state.panel_order.iter().any(|name| name == group) {
            state.panel_order.push((*group).to_string());
            changed = true;
        }
    }
    if changed {
        state.ui_dirty = true;
    }
}

fn bring_to_front(state: &mut UiState, group: &'static str) {
    if let Some(index) = state.panel_order.iter().position(|name| name == group) {
        if index + 1 != state.panel_order.len() {
            let name = state.panel_order.remove(index);
            state.panel_order.push(name);
            state.ui_dirty = true;
        }
    }
}

fn all_groups(store: &Store) -> Vec<&'static str> {
    let mut out = Vec::new();
    for category in &CATEGORIES {
        for group in category.groups {
            if store.defs().iter().any(|def| def.group_en == *group) && !out.contains(group) {
                out.push(*group);
            }
        }
    }
    out
}

fn group_defs(store: &Store, group: &'static str) -> Vec<SettingDef> {
    store
        .defs()
        .iter()
        .filter(|def| def.group_en == group)
        .cloned()
        .collect()
}

fn dropdown_header(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    rect: Rect,
    header_h: f32,
) {
    let header = Rect::from_min_size(rect.min, egui::vec2(rect.width(), header_h));
    let painter = ui.painter().clone();
    let center_y = header.center().y;
    let brand = Rect::from_min_size(
        egui::pos2(header.left() + 20.0, center_y - 15.0),
        egui::vec2(132.0, 30.0),
    );
    painter.rect_filled(brand, 4, palette.surface);
    painter.rect_filled(
        Rect::from_min_size(
            egui::pos2(brand.left() + 1.0, brand.top() + 4.0),
            egui::vec2(2.5, brand.height() - 8.0),
        ),
        1,
        palette.accent,
    );
    painter.text(
        egui::pos2(brand.left() + 13.0, brand.center().y),
        Align2::LEFT_CENTER,
        "DarkClient",
        bold(13.0),
        palette.accent,
    );

    let pill_w = 424.0_f32.min(header.width() - 340.0).max(360.0);
    let pill = Rect::from_center_size(
        egui::pos2(header.center().x, header.center().y),
        egui::vec2(pill_w, 32.0),
    );
    painter.rect(
        pill,
        7,
        palette.surface,
        Stroke::new(1.0_f32, palette.border),
        StrokeKind::Inside,
    );
    let mut x = pill.left() + 12.0;
    painter.text(
        egui::pos2(x, pill.center().y),
        Align2::LEFT_CENTER,
        "Nocturne",
        bold(12.0),
        palette.accent,
    );
    x += 62.0;
    let lang_label = match store.lang() {
        Lang::En => "EN",
        Lang::Zh => "中文",
    };
    let lang_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(40.0, 22.0));
    if dropdown_button(ui, lang_rect, lang_label, palette, ("dropdown-lang", 0)) {
        store.set_lang(match store.lang() {
            Lang::En => Lang::Zh,
            Lang::Zh => Lang::En,
        });
    }
    x += 46.0;
    let reset_ui_rect =
        Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(64.0, 22.0));
    if dropdown_button(
        ui,
        reset_ui_rect,
        store.lang().pick("Reset UI", "重置布局"),
        palette,
        ("dropdown-reset-ui", 0),
    ) {
        state.panels.clear();
        state.panel_order.clear();
        state.ui_dirty = true;
    }
    x += 70.0;
    let reset_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(94.0, 22.0));
    if dropdown_button(
        ui,
        reset_rect,
        store.lang().pick("Reset Settings", "恢复默认"),
        palette,
        ("dropdown-reset", 0),
    ) {
        state.reset_requested = true;
    }
    x += 100.0;
    let shell_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(64.0, 22.0));
    if dropdown_button(ui, shell_rect, "Fatality", palette, ("dropdown-shell", 0)) {
        state.shell = Shell::Fatality;
        state.slider_drag = None;
        state.ui_dirty = true;
        ui.ctx().request_repaint();
    }
    let module_text = format!(
        "F6  {}",
        if state.module_on {
            store.lang().pick("Module ON", "模块开")
        } else {
            store.lang().pick("Module OFF", "模块关")
        }
    );
    painter.text(
        egui::pos2(header.right() - 20.0, center_y),
        Align2::RIGHT_CENTER,
        module_text,
        FontId::proportional(10.5),
        if state.module_on {
            palette.accent
        } else {
            palette.text_dim
        },
    );
}

fn dropdown_button(
    ui: &mut Ui,
    rect: Rect,
    label: &str,
    palette: Palette,
    id: impl std::hash::Hash,
) -> bool {
    let response = ui.interact(rect, ui.make_persistent_id(id), Sense::click());
    let hover =
        ui.ctx()
            .animate_bool_with_time(response.id.with("hover"), response.hovered(), 0.12);
    if hover > 0.001 {
        ui.painter().rect_filled(
            rect,
            4,
            palette.surface.lerp_to_gamma(palette.surface_hover, hover),
        );
    }
    if hover > 0.02 {
        ui.painter().rect_stroke(
            rect,
            4,
            Stroke::new(
                1.0_f32,
                Color32::TRANSPARENT.lerp_to_gamma(palette.accent_dim, hover),
            ),
            StrokeKind::Inside,
        );
    }
    ui.painter().text(
        rect.center(),
        Align2::CENTER_CENTER,
        label,
        FontId::proportional(9.5),
        palette.text_dim.lerp_to_gamma(palette.text, hover),
    );
    response.clicked()
}

#[allow(clippy::too_many_arguments)]
fn dropdown_panel(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    group: &'static str,
    defs: &[SettingDef],
    rect: Rect,
    body: Rect,
    origin: Pos2,
    row_cap: f32,
    searching: bool,
) {
    let panel = state.panels.get(group).cloned().unwrap_or_default();
    let max_x = (rect.width() - DROPDOWN_PANEL_W - 8.0).max(0.0);
    let max_y = (rect.height() - FOOTER_H - 30.0).max(70.0);
    let x = panel.x.clamp(0.0, max_x);
    let y = panel.y.clamp(70.0, max_y);
    let pos = egui::pos2(origin.x + x, origin.y + y - 70.0);
    let open = searching || !panel.collapsed;
    let max_rect = Rect::from_min_size(
        pos,
        egui::vec2(DROPDOWN_PANEL_W, (body.bottom() - pos.y).max(30.0)),
    );
    ui.scope_builder(
        egui::UiBuilder::new()
            .max_rect(max_rect)
            .layout(egui::Layout::top_down(egui::Align::Min))
            .id_salt(("dropdown-panel", group)),
        |ui| {
            ui.set_clip_rect(max_rect.intersect(body).intersect(ui.clip_rect()));
            egui::Frame::new()
                .fill(palette.surface)
                .corner_radius(palette.radius)
                .stroke(Stroke::new(1.0_f32, palette.border))
                .show(ui, |ui| {
                    ui.set_width(DROPDOWN_PANEL_W);
                    let (header, _) =
                        ui.allocate_exact_size(egui::vec2(DROPDOWN_PANEL_W, 30.0), Sense::hover());
                    ui.painter().text(
                        egui::pos2(header.left() + 11.0, header.center().y),
                        Align2::LEFT_CENTER,
                        group_label(store, group),
                        bold(12.0),
                        palette.text,
                    );
                    let t = ui.ctx().animate_bool_with_time(
                        ui.make_persistent_id(("panel-chevron", group)),
                        open,
                        0.12,
                    );
                    draw_chevron(
                        ui.painter(),
                        egui::pos2(header.right() - 18.0, header.center().y),
                        t,
                        palette.text_muted,
                    );
                    ui.painter().line_segment(
                        [
                            egui::pos2(header.left(), header.bottom() - 0.5),
                            egui::pos2(header.right(), header.bottom() - 0.5),
                        ],
                        Stroke::new(1.5_f32, palette.accent.gamma_multiply(0.8)),
                    );
                    if open {
                        ui.add_space(3.0);
                        let available =
                            (body.bottom() - (rect.top() + y) - 30.0 - 7.0).clamp(60.0, 230.0);
                        let max_h = available.min(row_cap);
                        egui::ScrollArea::vertical()
                            .id_salt(("dropdown-panel-scroll", group))
                            .max_height(max_h)
                            .auto_shrink([false, true])
                            .show(ui, |ui| {
                                ui.set_width(DROPDOWN_PANEL_W);
                                for def in defs {
                                    widgets::setting_row(ui, store, state, def, palette, true);
                                    ui.add_space(1.0);
                                }
                            });
                        ui.add_space(4.0);
                    }
                });
        },
    );
    let drag_rect = Rect::from_min_size(pos, egui::vec2(DROPDOWN_PANEL_W - 26.0, 30.0));
    let drag_response = ui.interact(
        drag_rect,
        ui.make_persistent_id(("dropdown-drag", group)),
        Sense::click_and_drag(),
    );
    let arrow_rect = Rect::from_min_size(
        egui::pos2(pos.x + DROPDOWN_PANEL_W - 24.0, pos.y + 5.0),
        egui::vec2(20.0, 20.0),
    );
    let arrow_response = ui.interact(
        arrow_rect,
        ui.make_persistent_id(("dropdown-toggle", group)),
        Sense::click(),
    );
    if arrow_response.clicked() {
        if let Some(panel) = state.panels.get_mut(group) {
            panel.collapsed = !panel.collapsed;
        }
        state.ui_dirty = true;
        bring_to_front(state, group);
    } else if drag_response.dragged() {
        let delta = drag_response.drag_delta();
        let max_x = (rect.width() - DROPDOWN_PANEL_W - 8.0).max(0.0);
        let max_y = (rect.height() - FOOTER_H - 30.0).max(70.0);
        if let Some(panel) = state.panels.get_mut(group) {
            panel.x = (panel.x.clamp(0.0, max_x) + delta.x).clamp(0.0, max_x);
            panel.y = (panel.y.clamp(70.0, max_y) + delta.y).clamp(70.0, max_y);
        }
        state.ui_dirty = true;
        bring_to_front(state, group);
    } else if drag_response.clicked() {
        bring_to_front(state, group);
    }
}

fn draw_chevron(painter: &egui::Painter, center: Pos2, open_t: f32, color: Color32) {
    let angle = (open_t - 1.0) * std::f32::consts::FRAC_PI_2;
    let rot = egui::emath::Rot2::from_angle(angle);
    let stroke = Stroke::new(1.4_f32, color);
    painter.line_segment(
        [
            center + rot * egui::vec2(-3.2, -1.5),
            center + rot * egui::vec2(0.0, 2.0),
        ],
        stroke,
    );
    painter.line_segment(
        [
            center + rot * egui::vec2(0.0, 2.0),
            center + rot * egui::vec2(3.2, -1.5),
        ],
        stroke,
    );
}
