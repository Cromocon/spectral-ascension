package cromocon.spectralascension.client;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Geometria del menu radiale del Workstaff: vertici delle voci (1-5), voce scelta dai tasti di movimento (angolo più
 * piccolo sotto i 90°, pari merito = fermo) e raggio scelto senza sovrapposizioni. Era il GameTest workstaff_menu_layout:
 * è geometria pura, senza server, quindi sta qui.
 */
class WorkstaffMenuLayoutTest {
    private static final String[] WANT = {"[[0, -60]]", "[[-60, 0], [60, 0]]", "[[0, -60], [52, 30], [-52, 30]]",
            "[[0, -60], [60, 0], [0, 60], [-60, 0]]", "[[0, -60], [57, -19], [35, 49], [-35, 49], [-57, -19]]"};
    private static final String[] WANT_PICK = {"[0, -1, -1, -1]", "[-1, 1, -1, 0]", "[0, 1, 2, 2]", "[0, 1, 2, 3]", "[0, 1, 3, 4]"};
    private static final int[][] DIRS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}; // su, destra, giù, sinistra

    @Test
    void verticesAndKeys() {
        for (int n = 1; n <= 5; n++) {
            int[][] v = WorkstaffMenuLayout.vertices(n, 60);
            int[] picks = new int[4];
            for (int d = 0; d < 4; d++) picks[d] = WorkstaffMenuLayout.pick(v, DIRS[d][0], DIRS[d][1]);
            assertEquals(WANT[n - 1], Arrays.deepToString(v), n + " voci: vertici");
            assertEquals(WANT_PICK[n - 1], Arrays.toString(picks), n + " voci: tasti su/destra/giù/sinistra");
        }
    }

    @Test
    void smallestRadiusWithoutOverlap() {
        int[] bounds = {-240, -135, 239, 113}; // 1920x1080 a GUI 4 (480x270), come in layout()
        for (int n = 1; n <= 5; n++) { // 6 voci da 112 px non stanno in 480x270: nessun menu ne ha 6
            int[] labels = new int[n];
            Arrays.fill(labels, 112); // "Select 3x3 mining mode"
            int r = WorkstaffMenuLayout.radius(labels, 41, bounds); // "Indietro"
            assertTrue(r >= 0, n + " voci: nessun raggio sta in 480x270");
            assertFalse(WorkstaffMenuLayout.overlap(WorkstaffMenuLayout.rects(r, labels, 41)), n + " voci: sovrapposte al raggio " + r);
            assertTrue(r == WorkstaffMenuLayout.MIN_RADIUS || WorkstaffMenuLayout.overlap(WorkstaffMenuLayout.rects(r - 1, labels, 41)),
                    n + " voci: il raggio " + r + " non è il più piccolo");
        }
    }

    @Test
    void breathingStaysInBoundsAndOnlyWidens() {
        int[] bounds = {-213, -120, 212, 95}; // 1280x720 a GUI 3, come in layout()
        int[] labels = {79, 135}; // «Spegni Foundry», «Spegni Inventory Insertion»
        int r = WorkstaffMenuLayout.radius(labels, 41, bounds);
        int b = WorkstaffMenuLayout.breathe(r, labels, 41, bounds);
        assertTrue(b >= r && b <= r + WorkstaffMenuLayout.BREATHING, "da " + r + " a " + b);
        assertEquals(r + WorkstaffMenuLayout.BREATHING, b, "qui c'è posto per tutti i 4 px");
        assertTrue(WorkstaffMenuLayout.rects(b, labels, 41).stream().allMatch(a -> a[0] >= bounds[0] && a[2] <= bounds[2]));
        int[] tight = {-240, -135, 239, 113}; // 4 etichette da 112 px a GUI 4: poco margine, si allarga solo finché sta nei limiti
        int[] wide = {112, 112, 112, 112};
        int rt = WorkstaffMenuLayout.radius(wide, 41, tight);
        int bt = WorkstaffMenuLayout.breathe(rt, wide, 41, tight);
        assertTrue(bt >= rt && bt <= rt + WorkstaffMenuLayout.BREATHING);
        assertTrue(WorkstaffMenuLayout.rects(bt, wide, 41).stream().allMatch(a -> a[0] >= tight[0] && a[1] >= tight[1] && a[2] <= tight[2] && a[3] <= tight[3]));
    }

    /**
     * Pagina Area del T9 (5 voci: 1x1, 5x5, 7x7, 9x9, 3x3) e del T7/T8 (4 voci) con le etichette corte «Area 7x7» (≈ 48 px):
     * a GUI 2, 3 e 4 su 1280x720 trovano un raggio senza sovrapposizioni e dentro la finestra, anche col centro «Indietro»,
     * e dopo breathe() restano dentro.
     */
    @Test
    void areaPageFitsAtEveryGuiScaleOn720p() {
        // 1280x720 a GUI 2 e 3 (a 4 non esiste: Minecraft vuole almeno 320x240, e 1280x720 darebbe 320x180, qui provato lo stesso),
        // 1920x1080 a GUI 4 (480x270)
        int[][] windows = {{640, 360}, {426, 240}, {320, 180}, {480, 270}};
        for (int[] win : windows) {
            int w = win[0], h = win[1], cx = w / 2, cy = h / 2; // imageHeight 256 centrata: il centro è a metà finestra
            for (int n = 4; n <= 5; n++) {
                int[] labels = new int[n];
                Arrays.fill(labels, 48);
                // come layout(): prima con 25 px per i suggerimenti sotto le etichette, poi senza
                int[] bounds = {-cx, -cy, w - cx - 1, h - cy - 25};
                int r = WorkstaffMenuLayout.radius(labels, 41, bounds);
                if (r < 0) {
                    bounds = new int[]{-cx, -cy, w - cx - 1, h - cy - 1};
                    r = WorkstaffMenuLayout.radius(labels, 41, bounds);
                }
                assertTrue(r >= 0, n + " voci a " + w + "x" + h + ": nessun raggio");
                r = WorkstaffMenuLayout.breathe(r, labels, 41, bounds);
                var rects = WorkstaffMenuLayout.rects(r, labels, 41);
                assertFalse(WorkstaffMenuLayout.overlap(rects), n + " voci a " + w + "x" + h + ": sovrapposte al raggio " + r);
                int[] fb = bounds;
                assertTrue(rects.stream().allMatch(a -> a[0] >= fb[0] && a[1] >= fb[1] && a[2] <= fb[2] && a[3] <= fb[3]),
                        n + " voci a " + w + "x" + h + ": fuori dalla finestra al raggio " + r);
            }
        }
    }

    /** Col pentagono i tasti di movimento sono 4: su, destra, giù (la voce in basso a sinistra), sinistra; la quarta resta al mouse. */
    @Test
    void pentagonKeysReachFourOfFive() {
        int[][] v = WorkstaffMenuLayout.vertices(5, 60);
        assertEquals(0, WorkstaffMenuLayout.pick(v, 0, -1));
        assertEquals(1, WorkstaffMenuLayout.pick(v, 1, 0));
        assertEquals(3, WorkstaffMenuLayout.pick(v, 0, 1)); // pari merito tra le due voci in basso: l'ultima in senso orario
        assertEquals(4, WorkstaffMenuLayout.pick(v, -1, 0));
    }

    /**
     * Le caselle delle voci si rimpiccioliscono col numero di voci, ma di poco: 1-2 voci come Spectrum (38), poi 37, 36, 34;
     * un passo vale al massimo 2 px (niente salti fra il quadrato del T7/T8 e il pentagono del T9), con 5 voci restano più
     * larghe di «Indietro» di almeno 6 px e contengono l'icona da 16 con 8 px di bordo per lato.
     */
    @Test
    void boxesShrinkSlowlyWithMoreEntries() {
        assertEquals(WorkstaffMenuLayout.BOX, WorkstaffMenuLayout.boxSize(1));
        assertEquals(WorkstaffMenuLayout.BOX, WorkstaffMenuLayout.boxSize(2));
        for (int n = 2; n <= 5; n++) {
            int step = WorkstaffMenuLayout.boxSize(n - 1) - WorkstaffMenuLayout.boxSize(n);
            assertTrue(step >= 0 && step <= 2, "da " + (n - 1) + " a " + n + " voci il lato cambia di " + step);
        }
        assertTrue(WorkstaffMenuLayout.boxSize(5) >= WorkstaffMenuLayout.SMALL + 6, "5 voci: troppo vicine a «Indietro»");
        assertTrue(WorkstaffMenuLayout.boxSize(5) >= 16 + 2 * 8, "5 voci: l'icona non entra con il bordo");
        assertTrue(WorkstaffMenuLayout.boxSize(4) - WorkstaffMenuLayout.boxSize(5) <= 2);
    }
}
