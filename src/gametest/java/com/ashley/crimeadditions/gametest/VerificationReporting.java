package com.ashley.crimeadditions.gametest;

import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import net.minecraft.gametest.framework.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import org.slf4j.LoggerFactory;

/** Development-only selection and reporting. Unavailable tests never enter the runner. */
@EventBusSubscriber(modid = "crimeadditions")
public final class VerificationReporting implements TestReporter {
    private static final Map<String, String> SKIPPED = new TreeMap<>();
    private final TestReporter log = new LogTestReporter();
    private final Map<String, GameTestInfo> results = new TreeMap<>();

    public static String unavailable(String name) {
        String[] mods = switch (name) {
            case "nativepressinstallprocessreusereloadremove" -> new String[]{"immersiveengineering"};
            case "installedoreids" -> new String[]{"ceconomy", "create", "immersiveengineering"};
            case "partymembersdonotsharetradeprogress" -> new String[]{"calemicrime"};
            default -> new String[0];
        };
        for (String mod : mods) if (!ModList.get().isLoaded(mod)) return "Required integration mod is absent: " + mod;
        if (name.equals("migrateandloadquestbook") && !Boolean.getBoolean("crimeadditions.questMigration"))
            return "Original-pack migration not selected; requires -PquestMigrationChecks and explicit read-only fixture paths";
        return null;
    }

    public static void register(Method method, Set<String> namespaces) {
        if (!method.isAnnotationPresent(GameTest.class)) return;
        String name = method.getName().toLowerCase(Locale.ROOT);
        String reason = unavailable(name);
        if (reason != null) skip(name, reason);
        else GameTestRegistry.register(method, namespaces);
    }

    private static void skip(String name, String reason) {
        SKIPPED.put(name, reason);
        LoggerFactory.getLogger(VerificationReporting.class).info("SKIPPED {}: {}", name, reason);
    }

    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        if (!GameTestHooks.isGametestServer() || Boolean.getBoolean("crimequestaddons.isolatedTests")) return;
        event.enqueueWork(() -> {
            GameTestHooks.registerGametests();
            GameTestRegistry.getAllTestFunctions().removeIf(test -> {
                String reason = unavailable(test.testName());
                if (reason == null) return false;
                skip(test.testName(), reason);
                return true;
            });
        });
    }

    @SubscribeEvent public static void started(ServerStartedEvent event) {
        if (GameTestHooks.isGametestServer()) GlobalTestReporter.replaceWith(new VerificationReporting());
    }

    @Override public void onTestFailed(GameTestInfo info) { log.onTestFailed(info); results.put(info.getTestName(), info); }
    @Override public void onTestSuccess(GameTestInfo info) { log.onTestSuccess(info); results.put(info.getTestName(), info); }

    @Override public void finish() {
        try {
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            var suite = document.createElement("testsuite");
            document.appendChild(suite);
            long failures = results.values().stream().filter(info -> info.getError() != null).count();
            suite.setAttribute("name", "CrimeAdditions GameTests");
            suite.setAttribute("tests", Integer.toString(results.size() + SKIPPED.size()));
            suite.setAttribute("failures", Long.toString(failures));
            suite.setAttribute("errors", "0");
            suite.setAttribute("skipped", Integer.toString(SKIPPED.size()));
            for (var entry : results.entrySet()) {
                var test = document.createElement("testcase");
                test.setAttribute("name", entry.getKey());
                test.setAttribute("classname", "crimeadditions.gametest");
                test.setAttribute("time", Double.toString(entry.getValue().getRunTime() / 1000.0));
                if (entry.getValue().getError() != null) {
                    var failure = document.createElement("failure");
                    failure.setAttribute("message", entry.getValue().getError().toString());
                    test.appendChild(failure);
                }
                suite.appendChild(test);
            }
            for (var entry : SKIPPED.entrySet()) {
                var test = document.createElement("testcase");
                test.setAttribute("name", entry.getKey());
                test.setAttribute("classname", "crimeadditions.gametest");
                test.setAttribute("time", "0");
                var skipped = document.createElement("skipped");
                skipped.setAttribute("message", entry.getValue());
                test.appendChild(skipped);
                suite.appendChild(test);
            }
            Path output = Path.of("test-results", "gametest.xml");
            Files.createDirectories(output.getParent());
            var transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(document), new StreamResult(output.toFile()));
            LoggerFactory.getLogger(VerificationReporting.class).info("VERIFICATION: {} passed, {} failed, {} skipped; report {}",
                    results.size() - failures, failures, SKIPPED.size(), output.toAbsolutePath());
        } catch (Exception error) { throw new IllegalStateException("Could not write GameTest results", error); }
    }
}
