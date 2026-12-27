use crate::{config::write_atomic, settings::Lang};
use std::{
    collections::{BTreeMap, VecDeque},
    fs,
    io::{self, Read},
    path::{Path, PathBuf},
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};

const MAX_MESSAGE: u64 = 256;
const ACK_TIMEOUT: Duration = Duration::from_secs(3);
const MAX_QUEUE: usize = 128;

fn read_limited(path: &Path) -> io::Result<String> {
    let mut text = String::new();
    fs::File::open(path)?
        .take(MAX_MESSAGE + 1)
        .read_to_string(&mut text)?;
    if text.len() as u64 > MAX_MESSAGE {
        return Err(io::Error::other("Message exceeds 256 bytes"));
    }
    Ok(text)
}

#[derive(Clone, Copy, PartialEq, Eq, Debug)]
pub enum HostStatus {
    Applied,
    WaitingForGame,
    NotReady,
    Unsupported,
    UnsupportedModule,
    Failed,
    ModuleFailed,
    Active,
    Idle,
    PausedScreen,
    PausedInactive,
    PausedWorld,
    NoMaterial,
}

impl HostStatus {
    pub fn label(self, lang: Lang) -> &'static str {
        match (self, lang) {
            (HostStatus::Applied, Lang::En) => "Saved · applied in game",
            (HostStatus::Applied, Lang::Zh) => "已保存 · 游戏已应用",
            (HostStatus::WaitingForGame, Lang::En) => "Saved · waiting for game",
            (HostStatus::WaitingForGame, Lang::Zh) => "已保存 · 等待游戏响应",
            (HostStatus::NotReady, Lang::En) => "Saved · waiting for a playable world",
            (HostStatus::NotReady, Lang::Zh) => "已保存 · 等待可玩世界",
            (HostStatus::Unsupported, Lang::En) => {
                "Saved · only single-player worlds are supported"
            }
            (HostStatus::Unsupported, Lang::Zh) => "已保存 · 仅支持单人世界",
            (HostStatus::UnsupportedModule, Lang::En) => {
                "Saved · not implemented on this host"
            }
            (HostStatus::UnsupportedModule, Lang::Zh) => "已保存 · 此版本未实现",
            (HostStatus::Failed, Lang::En) => {
                "Saved · label drawing failed; disable and enable to retry"
            }
            (HostStatus::Failed, Lang::Zh) => "已保存 · 标签绘制失败，关闭再开启重试",
            (HostStatus::ModuleFailed, Lang::En) => {
                "Saved · module failed; reopen the window or re-enter the world to retry"
            }
            (HostStatus::ModuleFailed, Lang::Zh) => {
                "已保存 · 模块失败，请重新打开窗口或重进世界重试"
            },
            (HostStatus::Active, Lang::En) => "Saved · running in game",
            (HostStatus::Active, Lang::Zh) => "已保存 · 游戏中运行",
            (HostStatus::Idle, Lang::En) => "Saved · waiting for trigger",
            (HostStatus::Idle, Lang::Zh) => "已保存 · 等待触发",
            (HostStatus::PausedScreen, Lang::En) => "Saved · paused (screen open)",
            (HostStatus::PausedScreen, Lang::Zh) => "已保存 · 界面打开，已暂停",
            (HostStatus::PausedInactive, Lang::En) => "Saved · paused (window inactive)",
            (HostStatus::PausedInactive, Lang::Zh) => "已保存 · 窗口失焦，已暂停",
            (HostStatus::PausedWorld, Lang::En) => "Saved · paused (game state)",
            (HostStatus::PausedWorld, Lang::Zh) => "已保存 · 游戏状态暂停",
            (HostStatus::NoMaterial, Lang::En) => "Saved · no usable blocks in hotbar",
            (HostStatus::NoMaterial, Lang::Zh) => "已保存 · 快捷栏无可用方块",
        }
    }
}

fn ack_valid(response: &str, request: &str) -> bool {
    let Some((intent, heartbeat)) = response.split_once('\n') else {
        return false;
    };
    if intent != request {
        return false;
    }
    match heartbeat.split_once(' ') {
        Some((_, tick)) => tick.parse::<i64>().is_ok(),
        None => heartbeat.parse::<i64>().is_ok(),
    }
}

fn applied_status(response: &str, request: &str) -> Option<HostStatus> {
    let (intent, heartbeat) = response.split_once('\n')?;
    if intent != request {
        return None;
    }
    let Some((kind, tick)) = heartbeat.split_once(' ') else {
        return heartbeat.parse::<i64>().ok().map(|_| HostStatus::Applied);
    };
    tick.parse::<i64>().ok()?;
    match kind {
        "failed" => Some(HostStatus::Failed),
        "module-failed" => Some(HostStatus::ModuleFailed),
        "not-ready" => Some(HostStatus::NotReady),
        "unsupported" => Some(HostStatus::Unsupported),
        "unsupported-module" => Some(HostStatus::UnsupportedModule),
        "active" => Some(HostStatus::Active),
        "idle" => Some(HostStatus::Idle),
        "paused-screen" => Some(HostStatus::PausedScreen),
        "paused-inactive" => Some(HostStatus::PausedInactive),
        "paused-world" => Some(HostStatus::PausedWorld),
        "no-material" => Some(HostStatus::NoMaterial),
        _ => None,
    }
}

fn session_id() -> String {
    use std::sync::atomic::{AtomicU64, Ordering};
    static COUNTER: AtomicU64 = AtomicU64::new(1);
    let count = COUNTER.fetch_add(1, Ordering::Relaxed);
    let nanos = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|duration| duration.as_nanos() as u64)
        .unwrap_or(0);
    let mut high = nanos ^ ((std::process::id() as u64) << 32) ^ count;
    let mut low = nanos.rotate_left(29) ^ count.wrapping_mul(0x9E37_79B9_7F4A_7C15);
    let mix = |mut value: u64| {
        value = (value ^ (value >> 30)).wrapping_mul(0xBF58_476D_1CE4_E5B9);
        value = (value ^ (value >> 27)).wrapping_mul(0x94D0_49BB_1331_11EB);
        value ^ (value >> 31)
    };
    high = mix(high);
    low = mix(low);
    let hex = format!("{high:016x}{low:016x}");
    format!(
        "{}-{}-{}-{}-{}",
        &hex[0..8],
        &hex[8..12],
        &hex[12..16],
        &hex[16..20],
        &hex[20..32]
    )
}

pub struct Bridge {
    root: PathBuf,
    session: String,
    revision: u64,
    queue: VecDeque<(String, String)>,
    busy: Option<(String, Instant)>,
    watch: Option<String>,
    last_message: Option<HostStatus>,
    last: BTreeMap<String, String>,
    last_hold: String,
    last_key: Option<String>,
    last_hello: Option<String>,
}

impl Bridge {
    pub fn from_env() -> Option<Self> {
        std::env::var_os("NOCTURNE_STATE")
            .or_else(|| std::env::var_os("NOCTURNE_GUI_STATE"))
            .filter(|value| !value.is_empty())
            .map(|value| Self::new(PathBuf::from(value)))
    }

    pub fn publish_key(&mut self, token: &str) -> Result<(), String> {
        if self.last_key.as_deref() == Some(token) {
            return Ok(());
        }
        write_atomic(&self.root.join("overlay-key"), token.as_bytes())
            .map_err(|error| format!("Cannot publish overlay key: {error}"))?;
        self.last_key = Some(token.to_string());
        Ok(())
    }

    pub fn new(root: PathBuf) -> Self {
        // 清理上次退出时残留的打开状态，忽略旧 hold 直到宿主写入新事件。
        // Clear stale hold from a previous run and ignore it until the host writes a new event.
        let stale_hold = read_limited(&root.join("hold")).unwrap_or_default();
        let last_hold = if stale_hold.starts_with("open ") {
            match write_atomic(&root.join("hold"), b"closed 0") {
                Ok(()) => "closed 0".to_string(),
                Err(_) => stale_hold,
            }
        } else {
            stale_hold
        };
        let session = session_id();
        if let Err(error) = write_atomic(&root.join("runtime"), session.as_bytes()) {
            eprintln!("Nocturne: cannot publish runtime marker: {error}");
        }
        Self {
            root,
            session,
            revision: 0,
            queue: VecDeque::new(),
            busy: None,
            watch: None,
            last_message: None,
            last: BTreeMap::new(),
            last_hold,
            last_key: None,
            last_hello: None,
        }
    }

    pub fn root(&self) -> &Path {
        &self.root
    }

    pub fn session(&self) -> &str {
        &self.session
    }

    fn queue_latest(&mut self, id: String, value: String) {
        if let Some(index) = self.queue.iter().position(|(queued, _)| queued == &id) {
            self.queue.remove(index);
        }
        self.queue.push_back((id, value));
        while self.queue.len() > MAX_QUEUE {
            self.queue.pop_front();
        }
    }

    fn queue_retry(&mut self, id: String, value: String) {
        if self.queue.iter().any(|(queued, _)| queued == &id) {
            return;
        }
        self.queue.push_front((id, value));
        if self.queue.len() > MAX_QUEUE {
            self.queue.pop_front();
        }
    }

    pub fn update(&mut self, values: &[(String, String)]) -> Result<Option<HostStatus>, String> {
        let hello = read_limited(&self.root.join("hello")).ok();
        if hello != self.last_hello {
            self.last_hello = hello;
            self.last.clear();
            self.queue.clear();
            self.busy = None;
            self.watch = None;
            self.last_message = None;
        }
        for (id, value) in values {
            if self.last.get(id) != Some(value) {
                self.last.insert(id.clone(), value.clone());
                self.queue_latest(id.clone(), value.clone());
            }
        }
        let mut status = None;
        let response = if self.busy.is_some() || self.watch.is_some() {
            read_limited(&self.root.join("ack")).unwrap_or_default()
        } else {
            String::new()
        };
        if let Some(request) = &self.watch
            && let Some(message) = applied_status(&response, request)
            && self.last_message != Some(message)
        {
            self.last_message = Some(message);
            status = Some(message);
        }
        if let Some((request, started)) = self.busy.clone() {
            let applied = ack_valid(&response, &request);
            if applied || started.elapsed() >= ACK_TIMEOUT {
                if !applied {
                    let fields: Vec<&str> = request.split(' ').collect();
                    if fields.len() == 5 {
                        self.queue_retry(fields[2].to_string(), fields[4].to_string());
                    }
                }
                self.busy = None;
            }
        }
        if self.busy.is_none()
            && let Some((id, value)) = self.queue.pop_front()
        {
            let next = self.revision + 1;
            let body = format!("1 {} {id} {next} {value}", self.session);
            if let Err(error) = write_atomic(&self.root.join("request"), body.as_bytes()) {
                // 写失败时把意图放回队首，保留 last 以免重复入队。
                // Put the intent back on failure; keep last so it is not queued twice.
                self.queue.push_front((id, value));
                return Err(format!(
                    "Cannot publish {}: {error}",
                    self.root.join("request").display()
                ));
            }
            self.revision = next;
            self.busy = Some((body.clone(), Instant::now()));
            self.watch = Some(body);
            self.last_message = None;
            status = Some(HostStatus::WaitingForGame);
        }
        Ok(status)
    }

    pub fn hold_event(&mut self) -> Option<bool> {
        let event = read_limited(&self.root.join("hold")).unwrap_or_default();
        if event == self.last_hold {
            return None;
        }
        self.last_hold = event.clone();
        if event.starts_with("open ") {
            Some(true)
        } else if event.starts_with("closed ") {
            Some(false)
        } else {
            None
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn values(items: &[(&str, &str)]) -> Vec<(String, String)> {
        items
            .iter()
            .map(|(id, value)| ((*id).to_string(), (*value).to_string()))
            .collect()
    }

    fn temp_dir(label: &str) -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("nocturne-bridge-{label}-{nanos}"))
    }

    #[test]
    fn publishes_sequentially_and_waits_for_ack() {
        let dir = temp_dir("queue");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        assert_eq!(
            bridge
                .update(&values(&[("names", "true"), ("nameScale", "125")]))
                .unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" names 1 true"), "{first}");
        assert!(first.starts_with("1 "));
        assert_eq!(
            bridge
                .update(&values(&[("names", "true"), ("nameScale", "125")]))
                .unwrap(),
            None
        );
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge
                .update(&values(&[("names", "true"), ("nameScale", "125")]))
                .unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" nameScale 2 125"), "{second}");
        fs::write(dir.join("ack"), format!("{second}\n8")).unwrap();
        assert_eq!(
            bridge
                .update(&values(&[("names", "true"), ("nameScale", "125")]))
                .unwrap(),
            Some(HostStatus::Applied)
        );
        assert_eq!(
            bridge
                .update(&values(&[("names", "true"), ("nameScale", "125")]))
                .unwrap(),
            None
        );
        bridge
            .update(&values(&[("names", "false"), ("nameScale", "150")]))
            .unwrap();
        let next = fs::read_to_string(dir.join("request")).unwrap();
        assert!(next.ends_with(" names 3 false"), "{next}");
        fs::write(dir.join("ack"), format!("{next}\nnot-ready 9")).unwrap();
        assert_eq!(
            bridge
                .update(&values(&[("names", "false"), ("nameScale", "150")]))
                .unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let scale = fs::read_to_string(dir.join("request")).unwrap();
        assert!(scale.ends_with(" nameScale 4 150"), "{scale}");
        fs::write(dir.join("ack"), format!("{scale}\nfailed 10")).unwrap();
        assert_eq!(
            bridge
                .update(&values(&[("names", "false"), ("nameScale", "150")]))
                .unwrap(),
            Some(HostStatus::Failed)
        );
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn rapid_same_id_changes_keep_only_latest() {
        let dir = temp_dir("merge-rapid");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        assert_eq!(
            bridge.update(&values(&[("scale", "1")])).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" scale 1 1"), "{first}");
        for value in ["2", "3", "4", "5"] {
            bridge.update(&values(&[("scale", value)])).unwrap();
        }
        assert_eq!(bridge.queue.len(), 1);
        assert_eq!(
            bridge.queue.front().map(|(id, value)| (id.as_str(), value.as_str())),
            Some(("scale", "5"))
        );
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("scale", "5")])).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" scale 2 5"), "{second}");
        assert_eq!(bridge.queue.len(), 0);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn interleaved_ids_merge_independently() {
        let dir = temp_dir("merge-interleaved");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        bridge.update(&values(&[("a", "1")])).unwrap();
        let first = fs::read_to_string(dir.join("request")).unwrap();
        bridge.update(&values(&[("b", "1"), ("a", "2"), ("c", "1")])).unwrap();
        assert_eq!(bridge.queue.len(), 3);
        bridge.update(&values(&[("b", "2"), ("c", "2"), ("a", "3")])).unwrap();
        assert_eq!(
            bridge
                .queue
                .iter()
                .map(|(id, value)| (id.as_str(), value.as_str()))
                .collect::<Vec<_>>(),
            vec![("b", "2"), ("c", "2"), ("a", "3")]
        );
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("a", "3"), ("b", "2"), ("c", "2")])).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" b 2 2"), "{second}");
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn queue_cap_drops_oldest_and_keeps_newest() {
        let dir = temp_dir("merge-cap");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        bridge.update(&values(&[("seed", "0")])).unwrap();
        let batch: Vec<(String, String)> = (0..200)
            .map(|i| (format!("id{i}"), format!("v{i}")))
            .collect();
        bridge.update(&batch).unwrap();
        assert_eq!(bridge.queue.len(), MAX_QUEUE);
        assert_eq!(
            bridge.queue.front().map(|(id, _)| id.as_str()),
            Some("id72")
        );
        assert_eq!(
            bridge.queue.back().map(|(id, _)| id.as_str()),
            Some("id199")
        );
        assert!(bridge.queue.iter().all(|(id, _)| id != "id0"));
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn timeout_does_not_resend_stale_value_with_newer_pending() {
        let dir = temp_dir("merge-timeout");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        bridge.update(&values(&[("names", "true")])).unwrap();
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" names 1 true"), "{first}");
        bridge.update(&values(&[("names", "false")])).unwrap();
        assert_eq!(bridge.queue.len(), 1);
        bridge.busy = Some((
            first,
            Instant::now() - ACK_TIMEOUT - Duration::from_secs(1),
        ));
        assert_eq!(
            bridge.update(&values(&[("names", "false")])).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" names 2 false"), "{second}");
        assert_eq!(bridge.revision, 2);
        assert_eq!(bridge.queue.len(), 0);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn failed_publish_keeps_request_queued() {
        let dir = temp_dir("retry");
        fs::create_dir_all(dir.join("request")).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        let input = values(&[("names", "true"), ("nameScale", "125")]);
        let error = bridge.update(&input).unwrap_err();
        assert!(error.contains("Cannot publish"), "{error}");
        assert_eq!(bridge.revision, 0);
        assert_eq!(bridge.queue.len(), 2);
        assert_eq!(bridge.last.get("names").map(String::as_str), Some("true"));
        fs::remove_dir(dir.join("request")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" names 1 true"), "{first}");
        assert_eq!(bridge.revision, 1);
        assert_eq!(bridge.update(&input).unwrap(), None);
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" nameScale 2 125"), "{second}");
        fs::write(dir.join("ack"), format!("{second}\n8")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), Some(HostStatus::Applied));
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn stale_open_hold_is_cleared_and_ignored() {
        let dir = temp_dir("stale-open-hold");
        fs::create_dir_all(&dir).unwrap();
        fs::write(dir.join("hold"), "open 1").unwrap();
        let mut bridge = Bridge::new(dir.clone());
        assert_eq!(bridge.hold_event(), None);
        assert_eq!(fs::read_to_string(dir.join("hold")).unwrap(), "closed 0");
        fs::write(dir.join("hold"), "open 2").unwrap();
        assert_eq!(bridge.hold_event(), Some(true));
        assert_eq!(bridge.hold_event(), None);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn stale_ack_and_hold_events_are_ignored() {
        let dir = temp_dir("stale");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        fs::write(dir.join("ack"), "old\n1").unwrap();
        bridge.update(&values(&[("names", "true")])).unwrap();
        let request = fs::read_to_string(dir.join("request")).unwrap();
        assert!(
            applied_status(&format!("{request}\n1"), &request).is_some(),
            "ack parser accepts the current request"
        );
        assert!(applied_status("wrong\n1", &request).is_none());
        fs::write(dir.join("hold"), "open 1").unwrap();
        assert_eq!(bridge.hold_event(), Some(true));
        assert_eq!(bridge.hold_event(), None);
        fs::write(dir.join("hold"), "closed 2").unwrap();
        assert_eq!(bridge.hold_event(), Some(false));
        assert_eq!(bridge.hold_event(), None);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn parses_all_status_tokens_and_rejects_unknown() {
        let request = "1 00000000-0000-0000-0000-000000000001 names 1 true";
        for (token, expected) in [
            ("failed", HostStatus::Failed),
            ("module-failed", HostStatus::ModuleFailed),
            ("not-ready", HostStatus::NotReady),
            ("unsupported", HostStatus::Unsupported),
            ("unsupported-module", HostStatus::UnsupportedModule),
            ("active", HostStatus::Active),
            ("idle", HostStatus::Idle),
            ("paused-screen", HostStatus::PausedScreen),
            ("paused-inactive", HostStatus::PausedInactive),
            ("paused-world", HostStatus::PausedWorld),
            ("no-material", HostStatus::NoMaterial),
        ] {
            let response = format!("{request}\n{token} 42");
            assert_eq!(
                applied_status(&response, request),
                Some(expected),
                "{token}"
            );
        }
        assert_eq!(
            applied_status(&format!("{request}\n42"), request),
            Some(HostStatus::Applied)
        );
        assert_eq!(
            applied_status(&format!("{request}\nfuture 42"), request),
            None
        );
        assert!(ack_valid(&format!("{request}\nfuture 42"), request));
        assert!(ack_valid(&format!("{request}\n42"), request));
        assert!(!ack_valid(&format!("{request}\nactive nope"), request));
        assert!(!ack_valid("other\nfuture 42", request));
        assert_eq!(
            applied_status(&format!("{request}\nactive nope"), request),
            None
        );
        assert_eq!(applied_status(&format!("{request}\nactive"), request), None);
        assert_eq!(applied_status(&format!("other\nactive 42"), request), None);
    }

    #[test]
    fn new_status_tokens_clear_busy_without_requeue() {
        let dir = temp_dir("active-ack");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        let input = values(&[("names", "true")]);
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let request = fs::read_to_string(dir.join("request")).unwrap();
        fs::write(dir.join("ack"), format!("{request}\nactive 7")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), Some(HostStatus::Active));
        assert!(bridge.busy.is_none());
        assert!(bridge.queue.is_empty());
        assert_eq!(bridge.update(&input).unwrap(), None);
        fs::write(dir.join("ack"), format!("{request}\nactive 8")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), None);
        fs::write(dir.join("ack"), format!("{request}\npaused-screen 9")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::PausedScreen)
        );
        assert_eq!(fs::read_to_string(dir.join("request")).unwrap(), request);
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn unknown_token_ack_clears_busy_without_requeue_or_display() {
        let dir = temp_dir("unknown-ack");
        fs::create_dir_all(&dir).unwrap();
        let mut bridge = Bridge::new(dir.clone());
        let input = values(&[("names", "true")]);
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::WaitingForGame)
        );
        let request = fs::read_to_string(dir.join("request")).unwrap();
        assert_eq!(bridge.watch.as_deref(), Some(request.as_str()));
        fs::write(dir.join("ack"), format!("{request}\nfuture 7")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), None);
        assert!(bridge.busy.is_none());
        assert!(bridge.queue.is_empty());
        assert_eq!(bridge.revision, 1);
        assert_eq!(bridge.watch.as_deref(), Some(request.as_str()));
        assert_eq!(bridge.last_message, None);
        assert_eq!(fs::read_to_string(dir.join("request")).unwrap(), request);

        fs::write(dir.join("ack"), format!("{request}\nactive 8")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), Some(HostStatus::Active));
        assert_eq!(bridge.last_message, Some(HostStatus::Active));
        fs::write(dir.join("ack"), format!("{request}\nfuture 9")).unwrap();
        assert_eq!(bridge.update(&input).unwrap(), None);
        assert_eq!(bridge.last_message, Some(HostStatus::Active));
        assert_eq!(bridge.watch.as_deref(), Some(request.as_str()));
        fs::write(dir.join("ack"), format!("{request}\npaused-screen 10")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap(),
            Some(HostStatus::PausedScreen)
        );
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn writes_runtime_marker_and_survives_failure() {
        let dir = temp_dir("marker");
        fs::create_dir_all(&dir).unwrap();
        let bridge = Bridge::new(dir.clone());
        assert_eq!(
            fs::read_to_string(dir.join("runtime")).unwrap(),
            bridge.session()
        );
        assert_eq!(bridge.session().len(), 36);
        fs::remove_dir_all(dir).unwrap();

        let broken = temp_dir("marker-fail");
        fs::create_dir_all(broken.join("runtime")).unwrap();
        let bridge = Bridge::new(broken.clone());
        assert!(!bridge.session().is_empty());
        assert!(broken.join("runtime").is_dir());
        fs::remove_dir_all(broken).unwrap();
    }

    #[test]
    fn labels_are_localized() {
        for (status, en, zh) in [
            (
                HostStatus::Applied,
                "Saved · applied in game",
                "已保存 · 游戏已应用",
            ),
            (
                HostStatus::WaitingForGame,
                "Saved · waiting for game",
                "已保存 · 等待游戏响应",
            ),
            (
                HostStatus::NotReady,
                "Saved · waiting for a playable world",
                "已保存 · 等待可玩世界",
            ),
            (
                HostStatus::Unsupported,
                "Saved · only single-player worlds are supported",
                "已保存 · 仅支持单人世界",
            ),
            (
                HostStatus::UnsupportedModule,
                "Saved · not implemented on this host",
                "已保存 · 此版本未实现",
            ),
            (
                HostStatus::Failed,
                "Saved · label drawing failed; disable and enable to retry",
                "已保存 · 标签绘制失败，关闭再开启重试",
            ),
            (
                HostStatus::ModuleFailed,
                "Saved · module failed; reopen the window or re-enter the world to retry",
                "已保存 · 模块失败，请重新打开窗口或重进世界重试",
            ),
            (
                HostStatus::Active,
                "Saved · running in game",
                "已保存 · 游戏中运行",
            ),
            (
                HostStatus::Idle,
                "Saved · waiting for trigger",
                "已保存 · 等待触发",
            ),
            (
                HostStatus::PausedScreen,
                "Saved · paused (screen open)",
                "已保存 · 界面打开，已暂停",
            ),
            (
                HostStatus::PausedInactive,
                "Saved · paused (window inactive)",
                "已保存 · 窗口失焦，已暂停",
            ),
            (
                HostStatus::PausedWorld,
                "Saved · paused (game state)",
                "已保存 · 游戏状态暂停",
            ),
            (
                HostStatus::NoMaterial,
                "Saved · no usable blocks in hotbar",
                "已保存 · 快捷栏无可用方块",
            ),
        ] {
            assert_eq!(status.label(Lang::En), en);
            assert_eq!(status.label(Lang::Zh), zh);
        }
    }
}
