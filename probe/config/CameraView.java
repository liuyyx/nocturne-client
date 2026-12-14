package probe.config;

import java.util.Optional;

/** Normalizes host values without depending on a loader or an enum ordinal. */
public enum CameraView {
    FIRST_PERSON,
    THIRD_PERSON_BACK,
    THIRD_PERSON_FRONT,
    UNAVAILABLE;

    public static CameraView fromHost(Object value) {
        if (value instanceof Optional<?>) {
            value = ((Optional<?>) value).orElse(null);
        }
        if (value instanceof Integer) {
            switch ((Integer) value) {
                case 0: return FIRST_PERSON;
                case 1: return THIRD_PERSON_BACK;
                case 2: return THIRD_PERSON_FRONT;
                default: return UNAVAILABLE;
            }
        }
        if (value instanceof Enum<?>) {
            switch (((Enum<?>) value).name()) {
                case "FIRST_PERSON": return FIRST_PERSON;
                case "THIRD_PERSON_BACK": return THIRD_PERSON_BACK;
                case "THIRD_PERSON_FRONT": return THIRD_PERSON_FRONT;
                default: return UNAVAILABLE;
            }
        }
        return UNAVAILABLE;
    }
}
