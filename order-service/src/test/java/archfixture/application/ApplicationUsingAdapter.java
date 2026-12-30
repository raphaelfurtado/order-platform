package archfixture.application;

import archfixture.adapter.SomeAdapter;

/** Breaks the rule on purpose, to prove that the architecture test detects it. */
public class ApplicationUsingAdapter {

    private final SomeAdapter adapter = new SomeAdapter();
}
