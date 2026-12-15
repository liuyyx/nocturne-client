#[derive(Clone, Debug)]
pub struct Anim {
    pub duration_ms: f64,
    from: f64,
    target: f64,
    started_ms: f64,
    enabled: bool,
}

impl Anim {
    pub fn new(initial: f64, duration_ms: f64, enabled: bool) -> Self {
        Self {
            duration_ms,
            from: initial,
            target: initial,
            started_ms: 0.0,
            enabled,
        }
    }

    pub fn target(&self) -> f64 {
        self.target
    }

    pub fn enabled(&self) -> bool {
        self.enabled
    }

    pub fn set_enabled(&mut self, enabled: bool, now_ms: f64) {
        self.enabled = enabled;
        if !enabled {
            self.from = self.target;
            self.started_ms = now_ms;
        }
    }

    pub fn retarget(&mut self, target: f64, now_ms: f64) {
        if (target - self.target).abs() < f64::EPSILON {
            return;
        }
        self.from = self.value(now_ms);
        self.target = target;
        self.started_ms = now_ms;
    }

    pub fn value(&self, now_ms: f64) -> f64 {
        if !self.enabled {
            return self.target;
        }
        if self.duration_ms <= 0.0 {
            return self.target;
        }
        let progress = ((now_ms - self.started_ms) / self.duration_ms).clamp(0.0, 1.0);
        let eased = progress * progress * (3.0 - 2.0 * progress);
        self.from + (self.target - self.from) * eased
    }

    pub fn settled(&self, now_ms: f64) -> bool {
        !self.enabled || now_ms - self.started_ms >= self.duration_ms
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn run(hz: f64) -> f64 {
        let mut anim = Anim::new(0.0, 160.0, true);
        anim.retarget(1.0, 0.0);
        let step = 1000.0 / hz;
        let mut now = 0.0;
        while now < 160.0 {
            now += step;
            let _ = anim.value(now);
        }
        anim.value(160.0)
    }

    #[test]
    fn endpoint_is_identical_at_30_60_144_hz() {
        for hz in [30.0, 60.0, 144.0] {
            assert!((run(hz) - 1.0).abs() < 1e-6, "{hz} Hz");
        }
    }

    #[test]
    fn reversing_mid_flight_is_continuous() {
        let mut anim = Anim::new(0.0, 160.0, true);
        anim.retarget(1.0, 0.0);
        let before = anim.value(70.0);
        anim.retarget(0.0, 70.0);
        let after = anim.value(70.0);
        assert!((before - after).abs() < 1e-6);
        assert!(anim.value(100.0) < before);
        assert_eq!(anim.value(230.0), 0.0);
    }

    #[test]
    fn disabled_animation_is_final_next_frame() {
        let mut anim = Anim::new(0.0, 160.0, false);
        anim.retarget(1.0, 0.0);
        assert_eq!(anim.value(0.0), 1.0);
        anim.retarget(0.0, 10.0);
        assert_eq!(anim.value(10.0), 0.0);
    }

    #[test]
    fn settled_boundary_is_not_early() {
        let mut anim = Anim::new(0.0, 160.0, true);
        anim.retarget(1.0, 0.0);
        assert!(!anim.settled(159.9));
        assert!(anim.settled(160.0));
        assert_eq!(anim.value(160.0), 1.0);
    }
}
