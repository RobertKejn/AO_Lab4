package org.example;

import java.util.List;

class RunResult {
    String log, summary;
    List<List<Specimen>> epochs;

    RunResult(String l, String s, List<List<Specimen>> e) {
        log = l;
        summary = s;
        epochs = e;
    }
}
