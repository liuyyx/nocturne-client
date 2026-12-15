use crate::{
    app::{TextDraft, UiState},
    settings::{Kind, SettingDef, Store, Value, format_number},
    theme::Palette,
};
use egui::{Align2, Color32, FontId, RichText, Sense, Stroke, StrokeKind, TextEdit, Ui};

pub fn setting_row(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    palette: Palette,
    compact: bool,
) {
    let enabled = def.unavailable.is_none() && store.read_only().is_none();
    let error = store.error(def.id).map(str::to_string);
    let unavailable = def.unavailable.map(|(en, zh)| store.lang().pick(en, zh));
    let side = if compact { 10 } else { 4 };
    let selected = state.selected_item == Some(def.id);
    egui::Frame::new()
        .fill(if selected {
            palette.elevated
        } else {
            Color32::TRANSPARENT
        })
        .corner_radius(2)
        .inner_margin(egui::Margin::symmetric(side, 0))
        .show(ui, |ui| {
            ui.set_width(ui.available_width());
            if matches!(def.kind, Kind::Multi(_)) {
                multi_row(ui, store, def, enabled, palette, compact);
            } else {
                row(ui, store, state, def, palette, enabled, compact);
            }
            if matches!(def.kind, Kind::Color) {
                let open = state.color_open == Some(def.id);
                let now = ui.input(|input| input.time) * 1000.0;
                if open || state.color_open.is_none() {
                    state.anim.retarget(if open { 1.0 } else { 0.0 }, now);
                }
                if !state.anim.settled(now) {
                    ui.ctx().request_repaint();
                }
                let t = if open || state.color_open.is_none() {
                    state.anim.value(now)
                } else {
                    0.0
                };
                if t > 0.001 {
                    let full_h = 56.0_f32;
                    let (slot, _) = ui.allocate_exact_size(
                        egui::vec2(ui.available_width(), full_h * t as f32),
                        Sense::hover(),
                    );
                    let full_rect =
                        egui::Rect::from_min_size(slot.min, egui::vec2(slot.width(), full_h));
                    let mut area = ui.new_child(
                        egui::UiBuilder::new()
                            .max_rect(full_rect)
                            .layout(egui::Layout::top_down(egui::Align::Min))
                            .id_salt(("color-editor", def.id)),
                    );
                    area.set_clip_rect(area.clip_rect().intersect(slot));
                    color_editor(&mut area, store, def, enabled && open, palette, compact);
                }
            }
            if let Some(reason) = unavailable {
                ui.label(RichText::new(reason).size(9.0).color(palette.text_muted));
            }
            if let Some(error) = error {
                ui.label(RichText::new(error).size(9.5).color(palette.danger));
            }
        });
}

fn row(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    palette: Palette,
    enabled: bool,
    compact: bool,
) {
    let control_width = match &def.kind {
        Kind::Toggle => 18.0,
        Kind::Radio(_) => {
            if compact {
                68.0
            } else {
                108.0
            }
        }
        Kind::Slider { .. } => {
            if compact {
                70.0
            } else {
                120.0
            }
        }
        Kind::Color => {
            if compact {
                30.0
            } else {
                44.0
            }
        }
        Kind::Key => {
            if compact {
                62.0
            } else {
                96.0
            }
        }
        Kind::Text { .. } => {
            if compact {
                68.0
            } else {
                126.0
            }
        }
        Kind::Button => {
            if compact {
                92.0
            } else {
                112.0
            }
        }
        Kind::Multi(_) => 0.0,
    };
    if matches!(def.kind, Kind::Button) {
        ui.allocate_ui_with_layout(
            egui::vec2(ui.available_width(), 24.0),
            egui::Layout::right_to_left(egui::Align::Center),
            |ui| {
                ui.add_enabled_ui(enabled, |ui| {
                    control(ui, store, state, def, palette, compact);
                });
            },
        );
        return;
    }
    let label_color = if enabled {
        palette.text_dim
    } else {
        palette.text_muted
    };
    let row_height = 24.0;
    ui.allocate_ui_with_layout(
        egui::vec2(ui.available_width(), row_height),
        egui::Layout::left_to_right(egui::Align::Center),
        |ui| {
            let label_width = (ui.available_width() - control_width - 6.0).max(24.0);
            ui.allocate_ui_with_layout(
                egui::vec2(label_width, row_height),
                egui::Layout::left_to_right(egui::Align::Center),
                |ui| {
                    let response = ui.add(
                        egui::Label::new(
                            RichText::new(store.title(def))
                                .size(if compact { 11.5 } else { 12.0 })
                                .color(label_color),
                        )
                        .truncate()
                        .selectable(false),
                    );
                    response.on_hover_text(store.title(def));
                },
            );
            ui.allocate_ui_with_layout(
                egui::vec2(ui.available_width(), row_height),
                egui::Layout::right_to_left(egui::Align::Center),
                |ui| {
                    ui.add_enabled_ui(enabled, |ui| {
                        control(ui, store, state, def, palette, compact);
                    });
                },
            );
        },
    );
}

fn multi_row(
    ui: &mut Ui,
    store: &mut Store,
    def: &SettingDef,
    enabled: bool,
    palette: Palette,
    compact: bool,
) {
    let Kind::Multi(options) = def.kind else {
        return;
    };
    ui.allocate_ui_with_layout(
        egui::vec2(ui.available_width(), 24.0),
        egui::Layout::left_to_right(egui::Align::Center),
        |ui| {
            ui.label(
                RichText::new(store.title(def))
                    .size(if compact { 11.5 } else { 12.0 })
                    .color(if enabled {
                        palette.text_dim
                    } else {
                        palette.text_muted
                    }),
            );
        },
    );
    ui.add_space(2.0);
    let mut bits = match store.get(def.id) {
        Some(Value::Multi(value)) => *value,
        _ => 0,
    };
    let before = bits;
    ui.horizontal_wrapped(|ui| {
        ui.spacing_mut().item_spacing = egui::vec2(6.0, 3.0);
        for (index, (id, _)) in options.iter().enumerate() {
            let mut on = bits & (1 << index) != 0;
            let clicked = check_box(ui, on, enabled, palette, 12.0);
            if clicked {
                on = !on;
                bits ^= 1 << index;
            }
            ui.label(
                RichText::new(store.option_label(id))
                    .size(10.5)
                    .color(if enabled && on {
                        palette.text
                    } else if enabled {
                        palette.text_dim
                    } else {
                        palette.text_muted
                    }),
            );
        }
    });
    if bits != before {
        set(store, def.id, Value::Multi(bits));
    }
    ui.add_space(2.0);
}

fn control(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    palette: Palette,
    compact: bool,
) {
    match &def.kind {
        Kind::Toggle => {
            let current = matches!(store.get(def.id), Some(Value::Bool(true)));
            let enabled = ui.is_enabled();
            if check_box(ui, current, enabled, palette, 13.0) {
                set(store, def.id, Value::Bool(!current));
            }
        }
        Kind::Radio(options) => {
            let selected = match store.get(def.id) {
                Some(Value::Int(value)) => *value,
                _ => -1,
            };
            let mut chosen = selected;
            let width = if compact { 68.0 } else { 108.0 };
            egui::ComboBox::from_id_salt(("radio", def.id))
                .width(width)
                .truncate()
                .selected_text(
                    RichText::new(
                        options
                            .get(selected.max(0) as usize)
                            .map(|(id, _)| store.option_label(id))
                            .unwrap_or("—"),
                    )
                    .size(10.5),
                )
                .show_ui(ui, |ui| {
                    for (index, (id, _)) in options.iter().enumerate() {
                        ui.selectable_value(&mut chosen, index as i64, store.option_label(id));
                    }
                });
            if chosen != selected && chosen >= 0 {
                set(store, def.id, Value::Int(chosen));
            }
        }
        Kind::Multi(_) => {}
        Kind::Slider {
            min,
            max,
            step,
            scale,
            unit,
        } => slider_control(
            ui,
            store,
            state,
            def,
            *min,
            *max,
            *step.max(&1),
            *scale,
            unit,
            palette,
            compact,
        ),
        Kind::Color => color(ui, store, state, def, palette, compact),
        Kind::Key => key(ui, store, state, def, palette, compact),
        Kind::Text { max_chars } => text(ui, store, state, def, *max_chars, palette, compact),
        Kind::Button => {
            let label = store.lang().pick("Restore defaults", "恢复默认");
            let width = if compact { 92.0 } else { 112.0 };
            let button = egui::Button::new(RichText::new(label).size(10.5).color(palette.text))
                .fill(palette.elevated)
                .stroke(Stroke::new(1.0_f32, palette.border))
                .min_size(egui::vec2(width, 19.0));
            if ui.add(button).clicked() {
                state.reset_requested = true;
            }
        }
    }
}

fn check_box(ui: &mut Ui, checked: bool, enabled: bool, palette: Palette, size: f32) -> bool {
    let sense = if enabled {
        Sense::click()
    } else {
        Sense::hover()
    };
    let (rect, response) = ui.allocate_exact_size(egui::vec2(size, size), sense);
    let hover = ui.ctx().animate_bool_with_time(
        response.id.with("hover"),
        response.hovered() && enabled,
        0.10,
    );
    let fill = if checked {
        palette.accent
    } else {
        palette.base
    };
    let stroke_color = if checked {
        palette.accent
    } else {
        palette.border.lerp_to_gamma(palette.text_dim, hover)
    };
    let painter = ui.painter();
    painter.rect(
        rect,
        egui::CornerRadius::same(2),
        fill,
        Stroke::new(1.0_f32, stroke_color),
        StrokeKind::Inside,
    );
    if checked {
        let check = Stroke::new(1.5_f32, palette.base);
        let left = rect.left() + size * 0.22;
        let mid = rect.left() + size * 0.44;
        let right = rect.left() + size * 0.78;
        let center_y = rect.center().y;
        painter.line_segment(
            [
                egui::pos2(left, center_y),
                egui::pos2(mid, center_y + size * 0.24),
            ],
            check,
        );
        painter.line_segment(
            [
                egui::pos2(mid, center_y + size * 0.24),
                egui::pos2(right, center_y - size * 0.25),
            ],
            check,
        );
    }
    response.clicked() && enabled
}

fn track_rect(rect: egui::Rect, width: f32) -> egui::Rect {
    let value_width = if width < 90.0 { 30.0 } else { 36.0 };
    egui::Rect::from_min_size(
        egui::pos2(rect.left(), rect.center().y - 1.5),
        egui::vec2((width - value_width - 2.0).max(12.0), 3.0),
    )
}

fn snap_pointer(
    pointer: egui::Pos2,
    rect: egui::Rect,
    width: f32,
    min: i64,
    max: i64,
    step: i64,
) -> i64 {
    let track = track_rect(rect, width);
    let ratio = ((pointer.x - track.left()) / track.width()).clamp(0.0, 1.0) as f64;
    let raw = min as f64 + ratio * (max - min) as f64;
    let step = step.max(1) as f64;
    let snapped = min + (((raw - min as f64) / step).round() as i64) * (step as i64);
    snapped.clamp(min, max)
}

#[allow(clippy::too_many_arguments)]
fn paint_range(
    ui: &Ui,
    rect: egui::Rect,
    response: &egui::Response,
    value: i64,
    min: i64,
    max: i64,
    label: &str,
    enabled: bool,
    palette: Palette,
    width: f32,
) {
    let track = track_rect(rect, width);
    let span = (max - min).max(1) as f32;
    let fraction = ((value - min) as f32 / span).clamp(0.0, 1.0);
    let hover = ui.ctx().animate_bool_with_time(
        response.id.with("hover"),
        response.hovered() && enabled,
        0.10,
    );
    let painter = ui.painter();
    painter.rect_filled(track, egui::CornerRadius::same(2), palette.elevated);
    if fraction > 0.0 {
        let mut filled = track;
        filled.set_width(track.width() * fraction);
        painter.rect_filled(filled, egui::CornerRadius::same(2), palette.accent);
    }
    if hover > 0.001 {
        let knob = egui::pos2(track.left() + track.width() * fraction, track.center().y);
        painter.circle_filled(knob, 2.0 * hover, palette.text);
    }
    painter.text(
        egui::pos2(rect.right(), rect.center().y),
        Align2::RIGHT_CENTER,
        label,
        FontId::proportional(if width < 90.0 { 9.5 } else { 10.0 }),
        if enabled {
            palette.text_dim
        } else {
            palette.text_muted
        },
    );
}

#[allow(clippy::too_many_arguments)]
fn range_control(
    ui: &mut Ui,
    value: i64,
    min: i64,
    max: i64,
    step: i64,
    label: &str,
    enabled: bool,
    palette: Palette,
    width: f32,
) -> Option<i64> {
    let sense = if enabled {
        Sense::click_and_drag()
    } else {
        Sense::hover()
    };
    let (rect, response) = ui.allocate_exact_size(egui::vec2(width, 20.0), sense);
    paint_range(
        ui, rect, &response, value, min, max, label, enabled, palette, width,
    );
    if enabled
        && (response.clicked() || response.dragged())
        && let Some(pointer) = response.interact_pointer_pos()
    {
        let snapped = snap_pointer(pointer, rect, width, min, max, step);
        if snapped != value {
            return Some(snapped);
        }
    }
    None
}

#[allow(clippy::too_many_arguments)]
fn slider_control(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    min: i64,
    max: i64,
    step: i64,
    scale: i64,
    unit: &str,
    palette: Palette,
    compact: bool,
) {
    let enabled = ui.is_enabled();
    let value = match store.get(def.id) {
        Some(Value::Int(value)) => *value,
        _ => min,
    };
    let width = if compact { 70.0 } else { 120.0 };
    let sense = if enabled {
        Sense::click_and_drag()
    } else {
        Sense::hover()
    };
    let (rect, response) = ui.allocate_exact_size(egui::vec2(width, 20.0), sense);
    let mut preview = match state.slider_drag {
        Some((id, _, pending)) if id == def.id => pending,
        _ => value,
    };
    if enabled {
        if response.drag_stopped() {
            if let Some((id, original, pending)) = state.slider_drag.take()
                && id == def.id
            {
                let inside = ui
                    .input(|input| input.pointer.latest_pos())
                    .is_some_and(|pos| rect.contains(pos));
                if inside {
                    if pending != value {
                        set(store, def.id, Value::Int(pending));
                    }
                    preview = pending;
                } else {
                    preview = original;
                }
            }
        } else if response.dragged() {
            if let Some(pointer) = response.interact_pointer_pos() {
                let snapped = snap_pointer(pointer, rect, width, min, max, step);
                match &mut state.slider_drag {
                    Some((id, _, pending)) if *id == def.id => *pending = snapped,
                    _ => state.slider_drag = Some((def.id, value, snapped)),
                }
                preview = snapped;
            }
        } else if response.drag_started() {
            state.slider_drag = Some((def.id, value, value));
            preview = value;
        } else if response.clicked()
            && let Some(pointer) = response.interact_pointer_pos()
        {
            let snapped = snap_pointer(pointer, rect, width, min, max, step);
            preview = snapped;
            if snapped != value {
                set(store, def.id, Value::Int(snapped));
            }
        }
    }
    let mut label = format_number(preview, scale);
    label.push_str(unit);
    paint_range(
        ui, rect, &response, preview, min, max, &label, enabled, palette, width,
    );
}

fn set(store: &mut Store, id: &'static str, value: Value) {
    if let Err(error) = store.set(id, value) {
        store.set_error(id, Some(error));
    } else {
        store.set_error(id, None);
    }
}

fn key(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    palette: Palette,
    compact: bool,
) {
    let recording = state.recording == Some(def.id);
    let text = if recording {
        store.lang().pick("Press keys…", "按键…")
    } else {
        &store.value_label(def)
    };
    let width = if compact { 62.0 } else { 96.0 };
    let button = egui::Button::new(RichText::new(text).size(10.5).color(if recording {
        palette.accent
    } else {
        palette.text
    }))
    .fill(if recording {
        palette.accent.gamma_multiply(0.16)
    } else {
        palette.elevated
    })
    .stroke(Stroke::new(
        1.0_f32,
        if recording {
            palette.accent
        } else {
            palette.border
        },
    ))
    .min_size(egui::vec2(width, 19.0));
    if ui.add(button).clicked() {
        state.recording = Some(def.id);
    }
}

fn text(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    max_chars: usize,
    palette: Palette,
    compact: bool,
) {
    if !state.texts.contains_key(def.id) {
        let original = match store.get(def.id) {
            Some(Value::Text(text)) => text.clone(),
            _ => String::new(),
        };
        state.texts.insert(def.id, TextDraft::new(original));
    }
    let error = store.error(def.id).map(str::to_string);
    let draft = state.texts.get_mut(def.id).expect("draft");
    let width = if compact { 68.0 } else { 126.0 };
    let id = egui::Id::new(("text", def.id));
    let response = ui.add(
        TextEdit::singleline(&mut draft.text)
            .id(id)
            .font(FontId::proportional(11.0))
            .margin(egui::Margin::symmetric(5, 3))
            .desired_width(width)
            .text_color(if error.is_some() {
                palette.danger
            } else {
                palette.text
            }),
    );
    let had_focus = state.text_focus == Some(def.id);
    let escape = ui.input(|i| i.key_pressed(egui::Key::Escape))
        && (response.has_focus() || response.lost_focus() || had_focus);
    if escape {
        draft.text = draft.original.clone();
        state.text_focus = None;
        store.set_error(def.id, None);
        response.surrender_focus();
        return;
    }
    if response.has_focus() {
        state.text_focus = Some(def.id);
    } else if had_focus {
        state.text_focus = None;
    }
    if response.lost_focus() {
        let text = draft.text.clone();
        match store.set(def.id, Value::Text(text)) {
            Ok(()) => {
                draft.original = draft.text.clone();
                store.set_error(def.id, None);
            }
            Err(error) => {
                store.set_error(def.id, Some(error));
            }
        }
    }
    if response.changed() {
        let reason = text_problem(&draft.text, max_chars, store);
        store.set_error(def.id, reason);
    }
}

fn text_problem(text: &str, max_chars: usize, store: &Store) -> Option<String> {
    let length = text.chars().count();
    if length == 0 {
        Some(
            store
                .lang()
                .pick("Name cannot be empty", "名称不能为空")
                .to_string(),
        )
    } else if length > max_chars {
        Some(format!(
            "{} {length}/{max_chars}",
            store.lang().pick("Text too long:", "文本过长：")
        ))
    } else {
        None
    }
}

fn color(
    ui: &mut Ui,
    store: &mut Store,
    state: &mut UiState,
    def: &SettingDef,
    palette: Palette,
    compact: bool,
) {
    let argb = match store.get(def.id) {
        Some(Value::Color(value)) => *value,
        _ => 0xFFFF_FFFF,
    };
    let [a, r, g, b] = argb.to_be_bytes();
    let width = if compact { 30.0 } else { 44.0 };
    let (rect, response) = ui.allocate_exact_size(egui::vec2(width, 15.0), Sense::click());
    let open = state.color_open == Some(def.id);
    let painter = ui.painter();
    painter.rect(
        rect,
        egui::CornerRadius::same(2),
        Color32::from_rgba_unmultiplied(r, g, b, a),
        Stroke::new(
            1.0_f32,
            if response.hovered() || open {
                palette.accent_dim
            } else {
                palette.border
            },
        ),
        StrokeKind::Inside,
    );
    if response.clicked() {
        state.color_open = if open { None } else { Some(def.id) };
    }
    response.on_hover_text(format!("#{argb:08X}"));
}

fn color_editor(
    ui: &mut Ui,
    store: &mut Store,
    def: &SettingDef,
    enabled: bool,
    palette: Palette,
    compact: bool,
) {
    let argb = match store.get(def.id) {
        Some(Value::Color(value)) => *value,
        _ => 0xFFFF_FFFF,
    };
    let [a, r, g, b] = argb.to_be_bytes();
    let mut channels = [a, r, g, b];
    let labels = ["A", "R", "G", "B"];
    ui.add_space(3.0);
    for pair in [[0, 1], [2, 3]] {
        ui.horizontal(|ui| {
            ui.spacing_mut().item_spacing = egui::vec2(10.0, 3.0);
            for index in pair {
                ui.allocate_ui_with_layout(
                    egui::vec2(if compact { 68.0 } else { 100.0 }, 20.0),
                    egui::Layout::left_to_right(egui::Align::Center),
                    |ui| {
                        ui.label(RichText::new(labels[index]).size(9.0).color(if enabled {
                            palette.text_muted
                        } else {
                            palette.text_muted.gamma_multiply(0.6)
                        }));
                        let width = if compact { 52.0 } else { 82.0 };
                        let value = channels[index] as i64;
                        if let Some(next) = range_control(
                            ui,
                            value,
                            0,
                            255,
                            1,
                            &value.to_string(),
                            enabled,
                            palette,
                            width,
                        ) {
                            channels[index] = next as u8;
                            let [a, r, g, b] = channels;
                            set(
                                store,
                                def.id,
                                Value::Color(u32::from_be_bytes([a, r, g, b])),
                            );
                        }
                    },
                );
            }
        });
    }
    ui.add_space(3.0);
}
