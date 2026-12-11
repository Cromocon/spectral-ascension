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
    private static final String[] WANT_PICK = {"[0, -1, -1, -1]", "[-1, 1, -1, 0]", "[0, 1, -1, 2]", "[0, 1, 2, 3]", "[0, 1, -1, 4]"};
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
        int[] bounds = {-213, -120, 212, 98}; // 1280x720 a GUI 3, come in layout()
        int[] labels = {79, 135}; // «Spegni Foundry», «Spegni Inventory Insertion»
        int r = WorkstaffMenuLayout.radius(labels, 41, bounds);
        int b = WorkstaffMenuLayout.breathe(r, labels, 41, bounds);
        assertTrue(b >= r && b <= r + WorkstaffMenuLayout.BREATHING, "da " + r + " a " + b);
        assertEquals(r + WorkstaffMenuLayout.BREATHING, b, "qui c'è posto per tutti i 4 px");
        assertTrue(WorkstaffMenuLayout.rects(b, labels, 41).stream().allMatch(a -> a[0] >= bounds[0] && a[2] <= bounds[2]));
        int[] tight = {-240, -135, 239, 113}; // 4 etichette da 112 px a GUI 4: r = 83 è già al limite, si allarga di 1 px al massimo
        int[] wide = {112, 112, 112, 112};
        int rt = WorkstaffMenuLayout.radius(wide, 41, tight);
        assertTrue(WorkstaffMenuLayout.breathe(rt, wide, 41, tight) - rt <= 1);
    }
}
