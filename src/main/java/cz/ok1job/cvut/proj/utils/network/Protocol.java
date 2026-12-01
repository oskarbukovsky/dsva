package cz.ok1job.cvut.proj.utils.network;

import cz.ok1job.cvut.proj.utils.*;
import cz.ok1job.cvut.proj.utils.enums.SensorType;

public final class Protocol {

    public final class ProtocolFields {

        public static final BitField<SensorType> TYPE = new BitField<>(0, 2,
                value -> SensorType.values()[value],
                SensorType::value);

        // public static final BitField<Mode> MODE = new BitField<>(2, 2,
        // value -> Mode.values()[value],
        // Mode::value);

        // public static final BitField<State> STATE = new BitField<>(4, 2,
        // value -> State.values()[value],
        // State::value);
    }
}