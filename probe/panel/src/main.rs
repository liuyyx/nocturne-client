use gtk::{glib, prelude::*};
use std::{
    cell::{Cell, RefCell},
    collections::VecDeque,
    fs,
    io::{self, Read},
    path::Path,
    rc::Rc,
    time::{Duration, Instant},
};

#[derive(Clone, Copy, PartialEq, Debug)]
struct Config {
    names: bool,
    scale: u16,
}

const DEFAULTS: Config = Config {
    names: true,
    scale: 100,
};

fn read(path: &Path) -> io::Result<String> {
    let mut text = String::new();
    fs::File::open(path)?.take(257).read_to_string(&mut text)?;
    if text.len() > 256 {
        return Err(io::Error::other("Message exceeds 256 bytes"));
    }
    Ok(text)
}

// 配置为版本行加每行一个设置;旧版单行 "1 names true" 仍可读。
// Version line followed by one setting per line; legacy single-line files stay readable.
fn parse_config(text: &str) -> Result<Config, String> {
    let tokens: Vec<&str> = text.split_whitespace().collect();
    let mut config = DEFAULTS;
    let mut names = false;
    let mut scale = false;
    if tokens.first() != Some(&"1") {
        return Err(match tokens.first() {
            Some(version) => format!("Unsupported configuration version: {version}"),
            None => "Empty configuration; read only".into(),
        });
    }
    let mut index = 1;
    while index < tokens.len() {
        let id = tokens[index];
        let value = tokens
            .get(index + 1)
            .ok_or_else(|| format!("Missing value for {id}"))?;
        match id {
            "names" if !names => {
                config.names = match *value {
                    "true" => true,
                    "false" => false,
                    _ => return Err(format!("Invalid names value: {value}")),
                };
                names = true;
            }
            "nameScale" if !scale => {
                if !value.bytes().all(|byte| byte.is_ascii_digit()) {
                    return Err(format!("Invalid nameScale value: {value}"));
                }
                let percent: u16 = value
                    .parse()
                    .map_err(|_| format!("Invalid nameScale value: {value}"))?;
                if !(50..=200).contains(&percent) {
                    return Err(format!("nameScale out of range: {value}"));
                }
                config.scale = percent;
                scale = true;
            }
            "names" | "nameScale" => return Err(format!("Duplicate setting: {id}")),
            _ => return Err(format!("Unknown setting ID: {id}")),
        }
        index += 2;
    }
    Ok(config)
}

fn load(path: &Path) -> io::Result<Config> {
    match read(path) {
        Ok(text) => parse_config(&text).map_err(|message| io::Error::other(message)),
        Err(e) if e.kind() == io::ErrorKind::NotFound => Ok(DEFAULTS),
        Err(e) => Err(e),
    }
}

fn publish(path: &Path, value: &str) -> io::Result<()> {
    let tmp = path.with_extension("new");
    fs::write(&tmp, value)?;
    fs::rename(tmp, path)
}

fn save(path: &Path, config: Config) -> io::Result<()> {
    publish(
        path,
        &format!("1\nnames {}\nnameScale {}\n", config.names, config.scale),
    )
}

fn valid_intent(body: &str) -> bool {
    let fields: Vec<&str> = body.split(' ').collect();
    let [version, session, id, revision, value] = fields.as_slice() else {
        return false;
    };
    *version == "1"
        && session.len() == 36
        && session.bytes().enumerate().all(|(i, byte)| match i {
            8 | 13 | 18 | 23 => byte == b'-',
            _ => byte.is_ascii_digit() || matches!(byte, b'a'..=b'f'),
        })
        && revision.starts_with(|c: char| matches!(c, '1'..='9'))
        && revision.bytes().all(|byte| byte.is_ascii_digit())
        && revision.parse::<i64>().is_ok()
        && match *id {
            "names" => matches!(*value, "true" | "false"),
            "nameScale" => {
                value.bytes().all(|byte| byte.is_ascii_digit())
                    && value
                        .parse::<u16>()
                        .is_ok_and(|percent| (50..=200).contains(&percent))
            }
            _ => false,
        }
}

#[cfg(test)]
#[test]
fn intent_contract() {
    for line in include_str!("../../intent-cases.tsv").lines() {
        let (expected, body) = line.split_once('\t').unwrap();
        assert_eq!(valid_intent(body), expected == "accept", "{body}");
    }
    for line in include_str!("../../intent-cases-scale.tsv").lines() {
        let (expected, body) = line.split_once('\t').unwrap();
        assert_eq!(valid_intent(body), expected == "accept", "{body}");
    }
}

fn applied_status(response: &str, request: &str) -> Option<&'static str> {
    let (intent, heartbeat) = response.split_once('\n')?;
    // Only diagnose a version mismatch for our own session and revision.
    // 仅对本次会话和修订报告协议不兼容，忽略过期回执。
    if let Some((version, body)) = intent.split_once(' ')
        && version != "1"
        && version.parse::<u32>().is_ok()
        && request.strip_prefix("1 ") == Some(body)
        && valid_intent(request)
    {
        return Some("Saved · incompatible game protocol");
    }
    if intent != request || !valid_intent(intent) {
        return None;
    }
    let (tick, message) = match heartbeat.split_once(' ') {
        Some(("failed", tick)) => (
            tick,
            "Saved · label drawing failed; disable and enable to retry",
        ),
        Some(("not-ready", tick)) => (tick, "Saved · waiting for a playable world"),
        Some(("unsupported", tick)) => (tick, "Saved · only single-player worlds are supported"),
        Some(_) => return None,
        None => (heartbeat, "Saved · applied in game"),
    };
    tick.parse::<i64>().ok().map(|_| message)
}

#[test]
fn acknowledgment_reports_failure_for_current_intent_only() {
    let intent = "1 00000000-0000-0000-0000-000000000001 names 1 true";
    let disabled = "1 00000000-0000-0000-0000-000000000001 names 2 false";
    let scale = "1 00000000-0000-0000-0000-000000000001 nameScale 3 150";
    let future = format!("2 {}\n7", &intent[2..]);
    assert_eq!(
        applied_status(&future, intent),
        Some("Saved · incompatible game protocol")
    );
    assert_eq!(applied_status(&future, disabled), None);
    assert_eq!(
        applied_status(&format!("{intent}\nfailed 5"), intent),
        Some("Saved · label drawing failed; disable and enable to retry")
    );
    assert_eq!(
        applied_status(&format!("{intent}\nfailed 5"), disabled),
        None
    );
    assert_eq!(
        applied_status(&format!("{intent}\nunknown 5"), intent),
        None
    );
    assert_eq!(
        applied_status(&format!("{intent}\nnot-ready 5"), intent),
        Some("Saved · waiting for a playable world")
    );
    assert_eq!(
        applied_status(&format!("{intent}\nunsupported 5"), intent),
        Some("Saved · only single-player worlds are supported")
    );
    assert_eq!(
        applied_status(&format!("{intent}\n6"), intent),
        Some("Saved · applied in game")
    );
    // 字号请求同样按已应用回执处理,不套用名字绘制失败。
    // Scale requests use the same applied heartbeat and never the label fault.
    assert_eq!(
        applied_status(&format!("{scale}\n7"), scale),
        Some("Saved · applied in game")
    );
    assert_eq!(
        applied_status(&format!("{scale}\nfailed 7"), scale),
        Some("Saved · label drawing failed; disable and enable to retry")
    );
}

#[cfg(test)]
mod config_tests {
    use super::*;

    #[test]
    fn canonical_and_legacy_files() {
        assert_eq!(
            parse_config("1\nnames false\nnameScale 150\n"),
            Ok(Config {
                names: false,
                scale: 150
            })
        );
        assert_eq!(
            parse_config("1 names true"),
            Ok(Config {
                names: true,
                scale: 100
            })
        );
        assert_eq!(
            parse_config("1\nnameScale 50\n"),
            Ok(Config {
                names: true,
                scale: 50
            })
        );
    }

    #[test]
    fn invalid_values_are_explicit() {
        for (text, hint) in [
            ("1\nnameScale -10\n", "Invalid nameScale value"),
            ("1\nnameScale 201\n", "nameScale out of range"),
            ("1\nnameScale 49\n", "nameScale out of range"),
            ("1\nnameScale\n", "Missing value for nameScale"),
            ("1\naccent 10\n", "Unknown setting ID: accent"),
            ("1\nnames true\nnames false\n", "Duplicate setting: names"),
            ("2\nnames true\n", "Unsupported configuration version: 2"),
            ("", "Empty configuration"),
        ] {
            let error = parse_config(text).unwrap_err();
            assert!(error.contains(hint), "{text:?} -> {error}");
        }
    }

    #[test]
    fn save_round_trips_and_rejects_tampering() {
        let directory =
            std::env::temp_dir().join(format!("nocturne-config-{}", std::process::id()));
        fs::create_dir_all(&directory).unwrap();
        let path = directory.join("settings");
        let config = Config {
            names: false,
            scale: 125,
        };
        save(&path, config).unwrap();
        assert_eq!(load(&path).unwrap(), config);
        fs::write(&path, "1\nnameScale -5\n").unwrap();
        assert!(load(&path).is_err());
        fs::remove_dir_all(directory).unwrap();
    }
}

fn watch_hold(window: &gtk::ApplicationWindow, root: &Path) {
    // Keep overlay gestures in the client. A compositor title-bar drag
    // transfers the seat away from GTK before the button release arrives.
    window.set_decorated(false);
    let pressed = Rc::new(Cell::new(false));
    let pending = Rc::new(Cell::new(false));
    let events = gtk::EventControllerLegacy::new();
    events.set_propagation_phase(gtk::PropagationPhase::Capture);
    let buttons = pressed.clone();
    let close = pending.clone();
    let weak = window.downgrade();
    events.connect_event(move |_, event| {
        match event.event_type() {
            gtk::gdk::EventType::ButtonPress => buttons.set(true),
            gtk::gdk::EventType::ButtonRelease => {
                buttons.set(false);
                if close.replace(false)
                    && let Some(window) = weak.upgrade()
                {
                    window.set_visible(false);
                }
            }
            _ => {}
        }
        glib::Propagation::Proceed
    });
    window.add_controller(events);
    let keys = gtk::EventControllerKey::new();
    keys.set_propagation_phase(gtk::PropagationPhase::Capture);
    let weak = window.downgrade();
    let buttons = pressed.clone();
    let close = pending.clone();
    keys.connect_key_released(move |_, key, _, _| {
        if (key == gtk::gdk::Key::Shift_R || key == gtk::gdk::Key::Escape)
            && let Some(window) = weak.upgrade()
        {
            if buttons.get() {
                close.set(true);
            } else {
                window.set_visible(false);
            }
        }
    });
    window.add_controller(keys);
    window.connect_is_active_notify(move |window| {
        if !window.is_active() {
            pressed.set(false);
            pending.set(false);
            window.set_visible(false);
        }
    });
    let signal = root.join("hold");
    let mut last = read(&signal).unwrap_or_default();
    let weak = window.downgrade();
    glib::timeout_add_local(Duration::from_millis(25), move || {
        let Some(window) = weak.upgrade() else {
            return glib::ControlFlow::Break;
        };
        if let Ok(event) = read(&signal)
            && event != last
        {
            if event.starts_with("open ") {
                window.present();
            } else {
                window.set_visible(false);
            }
            last = event;
        }
        glib::ControlFlow::Continue
    });
}

fn main() -> io::Result<()> {
    let root = std::env::current_dir()?;
    let settings = root.join("settings");
    let overlay = std::env::var_os("NOCTURNE_HOLD").is_some();
    let app = gtk::Application::builder()
        .application_id("org.nocturne.Probe")
        .build();
    app.connect_activate(move |app| {
        if let Some(window) = app.active_window() {
            window.present();
            return;
        }
        let layout = gtk::Box::new(gtk::Orientation::Vertical, 16);
        layout.set_margin_top(24);
        layout.set_margin_bottom(24);
        layout.set_margin_start(24);
        layout.set_margin_end(24);
        let title = gtk::Label::new(Some("Scene markers"));
        title.add_css_class("title-2");
        title.set_xalign(0.0);
        layout.append(&title);
        let search = gtk::SearchEntry::builder()
            .placeholder_text("Filter settings")
            .build();
        layout.append(&search);
        let row = gtk::Box::new(gtk::Orientation::Horizontal, 12);
        let label = gtk::Label::new(Some("Show names"));
        label.set_hexpand(true);
        label.set_xalign(0.0);
        row.append(&label);
        let toggle = gtk::Switch::new();
        row.append(&toggle);
        layout.append(&row);
        let scale_row = gtk::Box::new(gtk::Orientation::Horizontal, 12);
        let scale_label = gtk::Label::new(Some("Name size (%)"));
        scale_label.set_hexpand(true);
        scale_label.set_xalign(0.0);
        scale_row.append(&scale_label);
        let scale = gtk::SpinButton::with_range(50.0, 200.0, 5.0);
        scale.set_numeric(true);
        scale_row.append(&scale);
        layout.append(&scale_row);
        let search_rows = (row.clone(), scale_row.clone());
        search.connect_search_changed(move |s| {
            let query = s.text().to_lowercase();
            search_rows.0.set_visible("show names".contains(&query));
            search_rows.1.set_visible("name size".contains(&query));
        });
        let status = gtk::Label::new(None);
        status.set_xalign(0.0);
        status.set_wrap(true);
        layout.append(&status);
        let window = gtk::ApplicationWindow::builder()
            .application(app)
            .title("Nocturne")
            .default_width(360)
            .resizable(false)
            .child(&layout)
            .build();
        if overlay {
            watch_hold(&window, &root);
        } else {
            window.present();
        }
        let initial = match load(&settings) {
            Ok(config) => config,
            Err(e) => {
                toggle.set_sensitive(false);
                scale.set_sensitive(false);
                status.set_text(&e.to_string());
                return;
            }
        };
        toggle.set_active(initial.names);
        scale.set_value(f64::from(initial.scale));

        // 保存意图立刻落盘;请求按顺序逐条发送并等待回执。
        // Persist intent immediately; send one request at a time, waiting for each ack.
        let config = Rc::new(Cell::new(initial));
        let queue: Rc<RefCell<VecDeque<(String, String)>>> = Rc::new(RefCell::new(VecDeque::new()));
        let session = glib::uuid_string_random();
        let revision = Rc::new(Cell::new(0u64));
        let busy: Rc<RefCell<Option<(String, Instant)>>> = Rc::new(RefCell::new(None));
        let config_file = settings.clone();
        let request_file = root.join("request");
        queue
            .borrow_mut()
            .push_back(("names".into(), initial.names.to_string()));
        queue
            .borrow_mut()
            .push_back(("nameScale".into(), initial.scale.to_string()));

        let saved = config.clone();
        let pending = queue.clone();
        let output = status.clone();
        let file = config_file.clone();
        toggle.connect_active_notify(move |s| {
            let mut next = saved.get();
            next.names = s.is_active();
            saved.set(next);
            if let Err(e) = save(&file, next) {
                output.set_text(&format!("Save failed: {e}"));
                return;
            }
            pending
                .borrow_mut()
                .push_back(("names".into(), next.names.to_string()));
        });
        let saved = config.clone();
        let pending = queue.clone();
        let output = status.clone();
        scale.connect_value_changed(move |s| {
            let value = s.value().round() as u16;
            let mut next = saved.get();
            if next.scale == value {
                return;
            }
            next.scale = value;
            saved.set(next);
            if let Err(e) = save(&config_file, next) {
                output.set_text(&format!("Save failed: {e}"));
                return;
            }
            pending
                .borrow_mut()
                .push_back(("nameScale".into(), value.to_string()));
        });

        let ack = root.join("ack");
        let weak = window.downgrade();
        let rev = revision.clone();
        let queue = queue.clone();
        let busy = busy.clone();
        let watch: Rc<RefCell<Option<String>>> = Rc::new(RefCell::new(None));
        let output = status.clone();
        glib::timeout_add_local(Duration::from_millis(100), move || {
            if weak.upgrade().is_none() {
                return glib::ControlFlow::Break;
            }
            let response = read(&ack).unwrap_or_default();
            // 回执沿用同一请求持续刷新:先到的未准备状态可以在后续帧转为已应用。
            // Keep reading the ack for the latest request: an early not-ready can become applied.
            if let Some(request) = watch.borrow().as_deref()
                && let Some(message) = applied_status(&response, request)
            {
                output.set_text(message);
            }
            let settled = busy.borrow().as_ref().is_none_or(|(request, started)| {
                applied_status(&response, request).is_some()
                    || started.elapsed() > Duration::from_secs(3)
            });
            if settled {
                *busy.borrow_mut() = None;
            }
            if settled && let Some((id, value)) = queue.borrow_mut().pop_front() {
                let next = rev.get() + 1;
                rev.set(next);
                let body = format!("1 {session} {id} {next} {value}");
                match publish(&request_file, &body) {
                    Ok(()) => {
                        output.set_text("Saved · waiting for game");
                        *watch.borrow_mut() = Some(body.clone());
                        *busy.borrow_mut() = Some((body, Instant::now()));
                    }
                    Err(e) => {
                        rev.set(0);
                        output.set_text(&format!("Save or sync failed: {e}"));
                    }
                }
            }
            glib::ControlFlow::Continue
        });
    });
    app.run();
    Ok(())
}
