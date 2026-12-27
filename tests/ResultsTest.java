package local.y2.discovery;

public class ResultsTest {
    public static void main(String[] args) {
        Results r = new Results();
        r.update("A", null, -1, true);
        r.update("B", "Headphones", 0x400, true);
        r.update("C", "Unrelated cached phone", 0x200, false);
        r.update("A", "AirPods Pro", -1, false);
        r.update("A", null, 0x400, true);
        assert r.rows.size() == 2;
        Results.Peer first = r.rows.get(0);
        assert first.firstNameMissing && first.firstClassMismatch;
        assert first.label().equals("AirPods Pro") && first.major == 0x400;
        assert r.rows.get(1).address.equals("B");
        r.update("D", "AirPods Pro", 0x100, true);
        assert r.rows.size() == 3 && r.rows.get(2).firstClassMismatch;
        r.update("E", null, 0x400, true);
        assert r.rows.get(3).label().equals("Unnamed device");
        System.out.println("Discovery event tests passed");
    }
}
