// Handlers for the script-availability guard self test (GuardSelfTest). The Java self test posts these custom
// ServerEvents at run time so each loader confirms the two guards that live in common/: the per-invocation
// execution budget aborts the runaway handler, and the Throwable catch drops the handler that throws an Error.
ServerEvents.selftestRunaway(e => { while (true) {} });
ServerEvents.selftestThrow(e => e.boom());
