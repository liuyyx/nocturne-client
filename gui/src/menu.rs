use crate::{
    app::UiState,
    settings::{Lang, SettingDef, Store},
    theme::{Palette, Shell, palette},
    widgets,
};
use egui::{Align2, Color32, FontId, Pos2, Rect, Sense, Stroke, StrokeKind, Ui};

const FATALITY_SIDEBAR: f32 = 148.0;
const HEADER_H: f32 = 42.0;
const FOOTER_H: f32 = 28.0;

fn bold(size: f32) -> FontId {
    FontId::new(size, egui::FontFamily::Name("bold".into()))
}

pub fn draw(ui: &mut Ui, store: &mut Store, state: &mut UiState) {
    let palette = palette(state.shell);
    let rect = ui.max_rect();
    ui.painter().rect_filled(rect, 0, palette.base);
    match state.shell {
        Shell::Fatality => fatality(ui, store, state, palette, rect),
        Shell::Dropdown => dropdown(ui, store, state, palette, rect),
    }
}

fn groups(store: &Store) -> Vec<&'static str> {
    let mut out = Vec::new();
    for def in store.defs() {
        if !out.contains(&def.group_en) {
            out.push(def.group_en);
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

fn group_label(store: &Store, group: &'static str) -> &'static str {
    match (store.lang(), group) {
        (Lang::Zh, "Rendering") => "渲染",
        (Lang::Zh, "Appearance") => "外观",
        (Lang::Zh, "Input") => "输入",
        (Lang::Zh, "Profile") => "档案",
        (_, other) => other,
    }
}

fn child(ui: &mut Ui, rect: Rect, id: &str, add: impl FnOnce(&mut Ui)) {
    ui.scope_builder(egui::UiBuilder::new().max_rect(rect).id_salt(id), |ui| {
        ui.set_clip_rect(rect.intersect(ui.clip_rect()));
        add(ui);
    });
}

fn fatality(ui: &mut Ui, store: &mut Store, state: &mut UiState, palette: Palette, rect: Rect) {
    let groups = groups(store);
    if state.category >= groups.len() {
        state.category = 0;
    }
    top_bar_fatality(ui, store, state, palette, rect, &groups);
    let footer = Rect::from_min_max(egui::pos2(rect.left(), rect.bottom() - FOOTER_H), rect.max);
    let body = Rect::from_min_max(
        egui::pos2(rect.left(), rect.top() + HEADER_H),
        egui::pos2(rect.right(), footer.top()),
    );
    sidebar(ui, store, state, palette, body, &groups);
    let main_rect = Rect::from_min_max(
        egui::pos2(rect.left() + FATALITY_SIDEBAR, body.top()),
        egui::pos2(rect.right(), body.bottom()),
    );
    let content = main_rect.shrink2(egui::vec2(14.0, 14.0));
    child(ui, content, "fatality-main", |ui| {
        egui::ScrollArea::vertical()
            .id_salt("fatality-scroll")
            .auto_shrink([false, false])
            .show(ui, |ui| {
                let width = ui.available_width();
                let gap = 12.0;
                if width >= 720.0 {
                    let col_w = ((width - gap * 2.0) / 3.0).floor();
                    ui.horizontal_top(|ui| {
                        ui.spacing_mut().item_spacing = egui::vec2(gap, gap);
                        column(ui, col_w, |ui| {
                            for index in 0..groups.len().min(2) {
                                group_card(ui, store, state, palette, &groups, index);
                            }
                        });
                        column(ui, col_w, |ui| {
                            preview_card(ui, store, palette);
                        });
                        column(ui, col_w, |ui| {
                            for index in 2..groups.len() {
                                group_card(ui, store, state, palette, &groups, index);
                            }
                        });
                    });
                } else {
                    let col_w = ((width - gap) / 2.0).max(180.0).floor();
                    ui.horizontal_top(|ui| {
                        ui.spacing_mut().item_spacing = egui::vec2(gap, gap);
                        column(ui, col_w, |ui| {
                            for index in 0..groups.len().min(2) {
                                group_card(ui, store, state, palette, &groups, index);
                            }
                        });
                        column(ui, col_w, |ui| {
                            for index in 2..groups.len() {
                                group_card(ui, store, state, palette, &groups, index);
                            }
                        });
                    });
                    ui.add_space(gap);
                    preview_card(ui, store, palette);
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
    groups: &[&'static str],
) {
    let top = Rect::from_min_size(rect.min, egui::vec2(rect.width(), HEADER_H));
    ui.painter().rect_filled(top, 0, palette.base);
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
    let tab_w = ((tabs_right - tabs_left) / groups.len().max(1) as f32).clamp(64.0, 96.0);
    for (index, group) in groups.iter().enumerate() {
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
        let label = group_label(store, group);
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
    groups: &[&'static str],
) {
    let side = Rect::from_min_max(
        body.min,
        egui::pos2(body.left() + FATALITY_SIDEBAR, body.bottom()),
    );
    ui.painter().rect_filled(side, 0, palette.base);
    ui.painter().line_segment(
        [
            egui::pos2(side.right(), side.top()),
            egui::pos2(side.right(), side.bottom()),
        ],
        Stroke::new(1.0_f32, Color32::from_rgb(0x20, 0x20, 0x20)),
    );
    let mut y = side.top() + 14.0;
    for (index, group) in groups.iter().enumerate() {
        let item = Rect::from_min_size(
            egui::pos2(side.left() + 4.0, y),
            egui::vec2(side.width() - 8.0, 28.0),
        );
        let response = ui.interact(
            item,
            ui.make_persistent_id(("fatality-side", index)),
            Sense::click(),
        );
        if response.clicked() {
            state.category = index;
        }
        let active = state.category == index;
        let hover =
            ui.ctx()
                .animate_bool_with_time(response.id.with("hover"), response.hovered(), 0.12);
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
                    egui::pos2(item.left() + 2.0, item.top() + 6.0),
                    egui::vec2(2.0, 16.0),
                ),
                1,
                palette.accent,
            );
        }
        ui.painter().text(
            egui::pos2(item.left() + 14.0, item.center().y),
            Align2::LEFT_CENTER,
            group_label(store, group),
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
        y += 28.0;
    }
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

fn group_card(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    groups: &[&'static str],
    index: usize,
) {
    let Some(group) = groups.get(index).copied() else {
        return;
    };
    let defs = group_defs(store, group);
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
            for def in &defs {
                widgets::setting_row(ui, store, state, def, palette, false);
            }
        });
    ui.add_space(12.0);
}

fn preview_card(ui: &mut Ui, store: &Store, palette: Palette) {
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
            let head = egui::pos2(center.x, rect.top() + 72.0);
            let stroke = Stroke::new(1.6_f32, palette.text_muted);
            painter.circle_stroke(head, 8.5, stroke);
            let shoulder_y = rect.top() + 104.0;
            let mut points = Vec::new();
            points.push(egui::pos2(center.x - 23.0, shoulder_y + 36.0));
            points.push(egui::pos2(center.x - 21.0, shoulder_y + 12.0));
            points.push(egui::pos2(center.x - 11.0, shoulder_y + 1.0));
            points.push(egui::pos2(center.x, shoulder_y - 2.0));
            points.push(egui::pos2(center.x + 11.0, shoulder_y + 1.0));
            points.push(egui::pos2(center.x + 21.0, shoulder_y + 12.0));
            points.push(egui::pos2(center.x + 23.0, shoulder_y + 36.0));
            painter.add(egui::Shape::line(points, stroke));
            painter.text(
                egui::pos2(center.x, rect.top() + 174.0),
                Align2::CENTER_CENTER,
                store.lang().pick("Preview unavailable", "暂无预览"),
                FontId::proportional(11.0),
                palette.text_dim,
            );
            painter.text(
                egui::pos2(center.x, rect.top() + 193.0),
                Align2::CENTER_CENTER,
                store.lang().pick("No game connected", "未连接游戏"),
                FontId::proportional(9.5),
                palette.text_muted,
            );
            painter.text(
                egui::pos2(rect.left() + 4.0, rect.bottom() - 10.0),
                Align2::LEFT_CENTER,
                if store.lang() == Lang::Zh {
                    "• 名称标签   • 边框"
                } else {
                    "• Name tags   • Frame"
                },
                FontId::proportional(9.0),
                palette.text_muted,
            );
            painter.text(
                egui::pos2(rect.right() - 4.0, rect.bottom() - 10.0),
                Align2::RIGHT_CENTER,
                store.lang().pick("Drag to turn", "拖动旋转"),
                FontId::proportional(9.0),
                palette.text_muted,
            );
        });
}

fn paint_footer(ui: &mut Ui, store: &Store, state: &UiState, palette: Palette, footer: Rect) {
    let painter = ui.painter();
    painter.rect_filled(footer, 0, palette.base);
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
    let info = egui::pos2(footer.left() + 38.0, center_y);
    painter.circle_stroke(info, 5.5, icon_stroke);
    painter.text(
        info,
        Align2::CENTER_CENTER,
        "i",
        FontId::proportional(8.0),
        palette.text_muted,
    );
    let hint = if store.lang() == Lang::Zh {
        "F6 模块   ·   Right Shift 覆盖"
    } else {
        "F6 module   ·   Right Shift overlay"
    };
    painter.text(
        egui::pos2(footer.left() + 52.0, center_y),
        Align2::LEFT_CENTER,
        hint,
        FontId::proportional(9.0),
        palette.text_muted,
    );
    painter.text(
        egui::pos2(footer.right() - 14.0, center_y),
        Align2::RIGHT_CENTER,
        &state.status,
        FontId::proportional(9.0),
        state.status_color,
    );
}

fn dropdown(ui: &mut Ui, store: &mut Store, state: &mut UiState, palette: Palette, rect: Rect) {
    ui.painter().rect_filled(rect, 0, palette.base);
    let header_h = 52.0;
    let footer_h = 26.0;
    dropdown_header(ui, store, state, palette, rect, header_h);
    let footer = Rect::from_min_max(egui::pos2(rect.left(), rect.bottom() - footer_h), rect.max);
    let body = Rect::from_min_max(
        egui::pos2(rect.left() + 20.0, rect.top() + header_h + 18.0),
        egui::pos2(rect.right() - 20.0, footer.top() - 8.0),
    );
    let groups = groups(store);
    let count = groups.len().max(1) as f32;
    let panel_w = ((body.width() - (count - 1.0) * 14.0) / count).clamp(168.0, 220.0);
    child(ui, body, "dropdown-body", |ui| {
        egui::ScrollArea::vertical()
            .id_salt("dropdown-scroll")
            .auto_shrink([false, false])
            .show(ui, |ui| {
                ui.with_layout(
                    egui::Layout::left_to_right(egui::Align::Min).with_main_wrap(true),
                    |ui| {
                        ui.spacing_mut().item_spacing = egui::vec2(14.0, 14.0);
                        for (index, group) in groups.iter().enumerate() {
                            column(ui, panel_w, |ui| {
                                dropdown_panel(ui, store, state, palette, group, index, panel_w);
                            });
                        }
                    },
                );
            });
    });
    let y = footer.center().y;
    ui.painter().text(
        egui::pos2(footer.left() + 16.0, y),
        Align2::LEFT_CENTER,
        &state.status,
        FontId::proportional(9.0),
        state.status_color,
    );
    ui.painter().text(
        egui::pos2(footer.right() - 16.0, y),
        Align2::RIGHT_CENTER,
        "Nocturne · shared settings",
        FontId::proportional(9.0),
        palette.text_muted,
    );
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

    let pill_w = 352.0_f32.min(header.width() - 330.0);
    let pill = Rect::from_center_size(
        egui::pos2(header.center().x, header.center().y),
        egui::vec2(pill_w.max(280.0), 32.0),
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
    x += 74.0;
    let lang_label = match store.lang() {
        Lang::En => "EN",
        Lang::Zh => "中文",
    };
    let lang_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(42.0, 22.0));
    if dropdown_button(ui, lang_rect, lang_label, palette, ("dropdown-lang", 0)) {
        store.set_lang(match store.lang() {
            Lang::En => Lang::Zh,
            Lang::Zh => Lang::En,
        });
    }
    x += 48.0;
    let reset_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(102.0, 22.0));
    if dropdown_button(
        ui,
        reset_rect,
        store.lang().pick("Reset Settings", "恢复默认"),
        palette,
        ("dropdown-reset", 0),
    ) {
        state.reset_requested = true;
    }
    x += 108.0;
    let shell_rect = Rect::from_min_size(egui::pos2(x, pill.top() + 5.0), egui::vec2(78.0, 22.0));
    if dropdown_button(ui, shell_rect, "Fatality", palette, ("dropdown-shell", 0)) {
        state.shell = Shell::Fatality;
        state.slider_drag = None;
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

fn dropdown_panel(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    palette: Palette,
    group: &'static str,
    index: usize,
    panel_w: f32,
) {
    let defs = group_defs(store, group);
    egui::Frame::new()
        .fill(palette.surface)
        .corner_radius(palette.radius)
        .stroke(Stroke::new(1.0_f32, palette.border))
        .show(ui, |ui| {
            ui.set_width(panel_w);
            let (header, response) =
                ui.allocate_exact_size(egui::vec2(panel_w, 30.0), Sense::hover());
            let _ = response;
            ui.painter().text(
                egui::pos2(header.left() + 11.0, header.center().y),
                Align2::LEFT_CENTER,
                group_label(store, group),
                bold(12.0),
                palette.text,
            );
            ui.painter().line_segment(
                [
                    egui::pos2(header.left(), header.bottom() - 0.5),
                    egui::pos2(header.right(), header.bottom() - 0.5),
                ],
                Stroke::new(1.5_f32, palette.accent.gamma_multiply(0.8)),
            );
            let _ = index;
            ui.add_space(3.0);
            for def in &defs {
                widgets::setting_row(ui, store, state, def, palette, true);
                ui.add_space(1.0);
            }
            ui.add_space(4.0);
        });
}
