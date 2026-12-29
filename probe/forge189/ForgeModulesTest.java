package nocturne;

public final class ForgeModulesTest {
    private static int checks;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError(label);
        }
    }

    public static void main(String[] args) {
        ModuleRuntime.Capabilities capabilities = new ModuleRuntime.Capabilities();
        capabilities.register("cap", new Object());
        ModuleRuntime runtime = new ModuleRuntime(capabilities);
        final int[] calls = {0};
        runtime.register(ModuleRuntime.ModuleSpec.builder("transient")
                .requires("cap")
                .phase(ModuleRuntime.Phase.TICK)
                .factory(new ModuleRuntime.Factory() {
                    @Override
                    public ModuleRuntime.Module create(
                            ModuleRuntime.CapabilityView view) {
                        return new ModuleRuntime.Module() {
                            @Override
                            public void tick(ModuleRuntime.TickContext context) {
                                calls[0]++;
                                if (calls[0] == 1) {
                                    throw new IllegalStateException("boom");
                                }
                            }

                            @Override
                            public void render(ModuleRuntime.RenderContext context) {
                            }
                        };
                    }
                })
                .build());
        runtime.start();
        runtime.enterWorld();
        runtime.tick();
        ModuleRuntime.Status failed = runtime.status("transient");
        check(failed.state == ModuleRuntime.State.FAILED, "first tick captures failure");
        check(failed.reason != null && failed.reason.contains("boom"),
                "failure reason recorded");
        check(ForgeModules.recoverFailed(runtime, "transient") != null,
                "recover returns prior failure reason");
        check(runtime.status("transient").state == ModuleRuntime.State.ENABLED,
                "failed module recovered to enabled");
        runtime.tick();
        check(calls[0] == 2, "module retried on next tick");
        check(runtime.status("transient").state == ModuleRuntime.State.ENABLED,
                "retry succeeded without further failure");
        check(ForgeModules.recoverFailed(runtime, "transient") == null,
                "healthy module is not reset again");
        System.out.println("ForgeModulesTest passed: " + checks + " checks");
    }
}
