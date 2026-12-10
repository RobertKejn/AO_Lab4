package org.example;

import java.util.List;

class RunResult {
    String log, summary;
    List<List<Individual>> epochs;

    RunResult(String l, String s, List<List<Individual>> e) {
        log = l;
        summary = s;
        epochs = e;
    }
}
