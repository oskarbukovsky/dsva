package cz.ok1job.cvut.dsva.utils.network;

import cz.ok1job.cvut.dsva.utils.*;
import cz.ok1job.cvut.dsva.utils.enums.WorkerType;

public final class Protocol {

    public final class ProtocolFields {

        public static final BitField<WorkerType> TYPE = new BitField<>(0, 2,
                value -> WorkerType.values()[value],
                WorkerType::value);

        // public static final BitField<Mode> MODE = new BitField<>(2, 2,
        // value -> Mode.values()[value],
        // Mode::value);

        // public static final BitField<State> STATE = new BitField<>(4, 2,
        // value -> State.values()[value],
        // State::value);
    }
}