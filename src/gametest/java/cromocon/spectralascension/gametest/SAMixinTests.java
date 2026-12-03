package cromocon.spectralascension.gametest;

import com.google.gson.JsonParser;
import cromocon.spectralascension.SpectralAscension;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static cromocon.spectralascension.gametest.SATestUtil.finish;

/**
 * Tutti i mixin comuni di spectral_ascension.mixins.json sono applicati. Un mixin che non si applica (bersaglio cambiato
 * da un aggiornamento di Spectrum, nome sbagliato nel json) non fa fallire nulla di esplicito: l'iniettore ha
 * {@code defaultRequire: 1} ma scatta solo se la classe bersaglio viene caricata, e un test funzionale può non toccarla.
 * Qui si caricano i bersagli (il Mixin li trasforma al caricamento) e si cerca nei loro metodi l'annotazione
 * {@code @MixinMerged}, che Mixin mette su ogni metodo che ha unito da un mixin e che dice quale. Si guardano solo i nostri
 * mixin, mai quelli di altre mod. I mixin client (sezione "client") non stanno nel server dei GameTest.
 */
@GameTestHolder(SpectralAscension.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SAMixinTests {
    private static final String CONFIG = "spectral_ascension.mixins.json";
    private static final String MIXIN_MERGED = "org.spongepowered.asm.mixin.transformer.meta.MixinMerged";

    private SAMixinTests() {
    }

    @GameTest(template = "empty")
    public static void all_common_mixins_applied(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(), report = new ArrayList<>();
        for (String mixin : commonMixins(problems)) check(mixin, problems, report);
        if (report.isEmpty() && problems.isEmpty()) problems.add("nessun mixin comune in " + CONFIG);
        finish(helper, "mixin applicati", problems, report);
    }

    /** I nomi completi dei mixin della sezione "mixins" del json (package + nome). */
    static List<String> commonMixins(List<String> problems) {
        List<String> names = new ArrayList<>();
        try (InputStream in = SAMixinTests.class.getClassLoader().getResourceAsStream(CONFIG)) {
            if (in == null) {
                problems.add(CONFIG + " non trovato nel classpath");
                return names;
            }
            var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            String pkg = json.get("package").getAsString();
            json.getAsJsonArray("mixins").forEach(e -> names.add(pkg + "." + e.getAsString()));
        } catch (Exception e) {
            problems.add(CONFIG + " illeggibile: " + e);
        }
        return names;
    }

    /** Controlla un mixin: carica i suoi bersagli e cerca nei loro metodi quelli uniti da lui. */
    static void check(String mixin, List<String> problems, List<String> report) {
        List<String> targets = targetsOf(mixin, problems);
        if (targets == null) return;
        if (targets.isEmpty()) {
            problems.add(mixin + ": nessun bersaglio nell'annotazione @Mixin");
            return;
        }
        for (String target : targets) {
            Class<?> cls;
            try {
                cls = Class.forName(target, false, SAMixinTests.class.getClassLoader());
            } catch (Throwable t) { // anche i LinkageError del Mixin quando un iniettore obbligatorio fallisce
                problems.add(mixin + ": il bersaglio " + target + " non si carica: " + t);
                continue;
            }
            int merged = 0;
            for (Method m : cls.getDeclaredMethods()) {
                for (var a : m.getDeclaredAnnotations()) {
                    if (a.annotationType().getName().equals(MIXIN_MERGED) && mixin.equals(mergedFrom(a))) merged++;
                }
            }
            if (merged == 0) problems.add(mixin + ": nessun metodo di " + target + " viene da questo mixin (non applicato)");
            else report.add(mixin.substring(mixin.lastIndexOf('.') + 1) + " -> " + cls.getSimpleName() + ": " + merged + " metodi uniti");
        }
    }

    private static String mergedFrom(java.lang.annotation.Annotation a) {
        try {
            return ((String) a.annotationType().getMethod("mixin").invoke(a)).replace('/', '.');
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** I bersagli dichiarati da @Mixin(value = ..., targets = ...), letti dal bytecode del mixin (che non si può caricare). */
    private static List<String> targetsOf(String mixin, List<String> problems) {
        String path = mixin.replace('.', '/') + ".class";
        try (InputStream in = SAMixinTests.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                problems.add(mixin + ": classe non trovata (" + path + ")");
                return null;
            }
            List<String> targets = new ArrayList<>();
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (!descriptor.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String n, Object value) {
                                    if (value instanceof Type t) targets.add(t.getClassName());
                                    else if (value instanceof String s) targets.add(s.replace('/', '.'));
                                }
                            };
                        }
                    };
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return targets;
        } catch (Exception e) {
            problems.add(mixin + ": bytecode illeggibile: " + e);
            return null;
        }
    }
}
