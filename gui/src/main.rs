mod anim;
mod app;
mod bridge;
mod config;
mod import;
mod keys;
mod layout;
mod menu;
mod settings;
mod theme;
mod widgets;

use std::{
    ffi::OsString,
    path::{Path, PathBuf},
};

fn state_directory() -> PathBuf {
    state_directory_from(std::env::var_os("NOCTURNE_GUI_STATE"))
}

fn state_directory_from(value: Option<OsString>) -> PathBuf {
    value
        .map(PathBuf::from)
        .unwrap_or_else(|| PathBuf::from("state"))
}

fn main() {
    let args: Vec<String> = std::env::args().skip(1).collect();
    if args.iter().any(|arg| arg == "--rollback") {
        if args.iter().any(|arg| arg == "--import-v1" || arg == "--overlay") {
            eprintln!("error: --rollback cannot be combined with --import-v1 or --overlay");
            std::process::exit(2);
        }
        let directory = state_directory();
        let config = config::ConfigFile::new(&directory);
        match config.rollback() {
            Ok(()) => println!(
                "restored {} from {}",
                config.path().display(),
                config.backup_path().display()
            ),
            Err(error) => {
                eprintln!("error: {error}");
                std::process::exit(1);
            }
        }
        return;
    }
    if let Some(index) = args.iter().position(|arg| arg == "--import-v1") {
        let Some(path) = args.get(index + 1) else {
            eprintln!("usage: nocturne-gui --import-v1 <modules.json> [--apply]");
            std::process::exit(2);
        };
        let apply = args.iter().any(|arg| arg == "--apply");
        let directory = state_directory();
        let action = if apply {
            import::Action::Apply
        } else {
            import::Action::Preview
        };
        if let Err(error) = import::run(Path::new(path), &directory, action) {
            eprintln!("error: {error}");
            std::process::exit(1);
        }
        return;
    }
    let overlay = args.iter().any(|arg| arg == "--overlay");
    if overlay
        && std::env::var_os("WAYLAND_DISPLAY").is_some()
        && std::env::var_os("DISPLAY").is_some()
    {
        // Winit Wayland ignores viewport visibility commands; overlay needs XWayland unmap.
        // SAFETY: called on the main thread before the event loop or any worker starts.
        unsafe { std::env::remove_var("WAYLAND_DISPLAY") };
    }
    if let Err(error) = app::run(overlay) {
        eprintln!("Nocturne: {error:?}");
        std::process::exit(1);
    }
}

#[cfg(test)]
mod tests {
    use super::state_directory_from;
    use std::{ffi::OsString, path::PathBuf};

    #[test]
    fn state_directory_defaults_to_state_and_honors_override() {
        assert_eq!(state_directory_from(None), PathBuf::from("state"));
        assert_eq!(
            state_directory_from(Some(OsString::from("/tmp/nocturne-state"))),
            PathBuf::from("/tmp/nocturne-state")
        );
    }
}
