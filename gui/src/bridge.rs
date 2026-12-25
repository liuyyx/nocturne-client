use crate::config::write_atomic;
use std::{
    collections::{BTreeMap, VecDeque},
    fs,
    io::{self, Read},
    path::{Path, PathBuf},
    time::{Duration, Instant, SystemTime, UNIX_EPOCH},
};

const MAX_MESSAGE: u64 = 256;
const ACK_TIMEOUT: Duration = Duration::from_secs(3);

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

fn applied_status(response: &str, request: &str) -> Option<&'static str> {
    let (intent, heartbeat) = response.split_once('\n')?;
    if intent != request {
        return None;
    }
    let Some((kind, tick)) = heartbeat.split_once(' ') else {
        return heartbeat
            .parse::<i64>()
            .ok()
            .map(|_| "Saved · applied in game");
    };
    tick.parse::<i64>().ok()?;
    match kind {
        "failed" => Some("Saved · label drawing failed; disable and enable to retry"),
        "not-ready" => Some("Saved · waiting for a playable world"),
        "unsupported" => Some("Saved · only single-player worlds are supported"),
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
    last_message: Option<String>,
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

    pub fn hold_open(&self) -> bool {
        self.last_hold.starts_with("open ")
    }

    pub fn new(root: PathBuf) -> Self {
        let last_hold = read_limited(&root.join("hold")).unwrap_or_default();
        Self {
            root,
            session: session_id(),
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

    pub fn update(&mut self, values: &[(String, String)]) -> Result<Option<String>, String> {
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
                self.queue.push_back((id.clone(), value.clone()));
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
            && self.last_message.as_deref() != Some(message)
        {
            self.last_message = Some(message.to_string());
            status = Some(message.to_string());
        }
        if let Some((request, started)) = self.busy.clone() {
            let applied = applied_status(&response, &request).is_some();
            if applied || started.elapsed() >= ACK_TIMEOUT {
                if !applied {
                    let fields: Vec<&str> = request.split(' ').collect();
                    if fields.len() == 5 {
                        self.queue.push_front((fields[2].to_string(), fields[4].to_string()));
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
            status = Some("Saved · waiting for game".into());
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
            bridge.update(&values(&[("names", "true"), ("nameScale", "125")])).unwrap().as_deref(),
            Some("Saved · waiting for game")
        );
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" names 1 true"), "{first}");
        assert!(first.starts_with("1 "));
        assert_eq!(
            bridge.update(&values(&[("names", "true"), ("nameScale", "125")])).unwrap(),
            None
        );
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("names", "true"), ("nameScale", "125")])).unwrap().as_deref(),
            Some("Saved · waiting for game")
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" nameScale 2 125"), "{second}");
        fs::write(dir.join("ack"), format!("{second}\n8")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("names", "true"), ("nameScale", "125")])).unwrap().as_deref(),
            Some("Saved · applied in game")
        );
        assert_eq!(
            bridge.update(&values(&[("names", "true"), ("nameScale", "125")])).unwrap(),
            None
        );
        bridge
            .update(&values(&[("names", "false"), ("nameScale", "150")]))
            .unwrap();
        let next = fs::read_to_string(dir.join("request")).unwrap();
        assert!(next.ends_with(" names 3 false"), "{next}");
        fs::write(dir.join("ack"), format!("{next}\nnot-ready 9")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("names", "false"), ("nameScale", "150")])).unwrap().as_deref(),
            Some("Saved · waiting for game")
        );
        let scale = fs::read_to_string(dir.join("request")).unwrap();
        assert!(scale.ends_with(" nameScale 4 150"), "{scale}");
        fs::write(dir.join("ack"), format!("{scale}\nfailed 10")).unwrap();
        assert_eq!(
            bridge.update(&values(&[("names", "false"), ("nameScale", "150")])).unwrap().as_deref(),
            Some("Saved · label drawing failed; disable and enable to retry")
        );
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
            bridge.update(&input).unwrap().as_deref(),
            Some("Saved · waiting for game")
        );
        let first = fs::read_to_string(dir.join("request")).unwrap();
        assert!(first.ends_with(" names 1 true"), "{first}");
        assert_eq!(bridge.revision, 1);
        assert_eq!(bridge.update(&input).unwrap(), None);
        fs::write(dir.join("ack"), format!("{first}\n7")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap().as_deref(),
            Some("Saved · waiting for game")
        );
        let second = fs::read_to_string(dir.join("request")).unwrap();
        assert!(second.ends_with(" nameScale 2 125"), "{second}");
        fs::write(dir.join("ack"), format!("{second}\n8")).unwrap();
        assert_eq!(
            bridge.update(&input).unwrap().as_deref(),
            Some("Saved · applied in game")
        );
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
}
