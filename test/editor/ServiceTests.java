package test.editor;

import editor.ds.LineNode;
import editor.history.CompositeCommand;
import editor.history.DeleteLineCommand;
import editor.history.EditCommand;
import editor.history.EditLineCommand;
import editor.history.HistoryManager;
import editor.history.InsertLineCommand;
import editor.model.TextDocument;
import editor.service.FileHandler;
import editor.service.SearchReplace;
import editor.service.SearchReplace.Match;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/*
 * Kiểm thử không dùng JUnit (chỉ cần javac + java).
 * Chạy: java -cp out editor.ServiceTests (thoát với mã 1 nếu có test hỏng)
 */
public class ServiceTests {
    private static int passed = 0;
    private static int failed = 0;

    public static int[] runAll() {
        passed = 0;
        failed = 0;

        System.out.println("FIND");
        testFind();
        System.out.println("REPLACE");
        testReplace();
        System.out.println("FileHandler");
        testFileHandler();
        System.out.println("Command Insert/Delete/Edit");
        testCommands();
        System.out.println("Gom nhóm EDIT");
        testGrouping();
        System.out.println("HISTORY LIMIT");
        testBudget();

        System.out.println();
        System.out.println("Kết quả: " + passed + " đạt, " + failed + " hỏng");
        return new int[]{passed, failed};
    }

    public static void main(String[] args) {
        if (runAll()[1] > 0) {
            System.exit(1);
        }
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("  ok   " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  FAIL " + name + " -> " + t);
        }
    }

    private static void eq(String what, Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(what + ": mong đợi <" + expected + "> nhưng được <" + actual + ">");
        }
    }

    private static void yes(String what, boolean cond) {
        if (!cond) {
            throw new AssertionError(what);
        }
    }

    //  tiện ích
    private static TextDocument docOf(String... lines) {
        TextDocument d = new TextDocument();
        for (String s : lines) {
            d.appendLineForLoad(s);
        }
        return d;
    }

    /** Nội dung văn bản dạng "a|b|c" để so sánh gọn. */
    private static String dump(TextDocument d) {
        StringBuilder sb = new StringBuilder();
        for (LineNode n = d.firstNode(); n != null; n = d.nextNode(n)) {
            if (sb.length() > 0) {
                sb.append('|');
            }
            sb.append(n.getText());
        }
        return sb.toString();
    }

    private static LineNode lineAt(TextDocument d, int number) {
        return d.getNodeAt(number);
    }

    private static void edit(HistoryManager hm, TextDocument d, LineNode n, String text) {
        hm.execute(new EditLineCommand(d, n, text));
    }

    //  FIND
    private static void testFind() {
        test("không tìm thấy", () -> {
            eq("số kết quả", 0, SearchReplace.findAll(docOf("abc", "def"), "xyz").size());
        });
        test("tìm thấy 1 lần (dòng và cột)", () -> {
            List<Match> r = SearchReplace.findAll(docOf("hello", "the world", "bye"), "world");
            eq("số kết quả", 1, r.size());
            eq("dòng", 2, r.get(0).line());
            eq("cột", 4, r.get(0).column());
        });
        test("nhiều lần trên cùng một dòng", () -> {
            List<Match> r = SearchReplace.findAll(docOf("abcabcabc"), "abc");
            eq("số kết quả", 3, r.size());
            eq("cột 1", 0, r.get(0).column());
            eq("cột 2", 3, r.get(1).column());
            eq("cột 3", 6, r.get(2).column());
        });
        test("nhiều dòng, nhiều lần", () -> {
            List<Match> r = SearchReplace.findAll(docOf("go go", "stop", "go"), "go");
            eq("số kết quả", 3, r.size());
            eq("dòng cuối", 3, r.get(2).line());
        });
        test("phân biệt hoa/thường", () -> {
            TextDocument d = docOf("Hello hello HELLO");
            eq("hello", 1, SearchReplace.findAll(d, "hello").size());
            eq("Hello", 1, SearchReplace.findAll(d, "Hello").size());
            eq("HELLO", 1, SearchReplace.findAll(d, "HELLO").size());
            eq("hELLO", 0, SearchReplace.findAll(d, "hELLO").size());
        });
        test("tiếng Việt có dấu", () -> {
            TextDocument d = docOf("Xin chào Việt Nam", "việt nam");
            eq("Việt", 1, SearchReplace.findAll(d, "Việt").size());
            eq("việt", 1, SearchReplace.findAll(d, "việt").size());
        });
        test("kết quả không chồng lấn", () -> {
            eq("aaa tìm aa", 1, SearchReplace.findAll(docOf("aaa"), "aa").size());
        });
        test("từ khóa rỗng", () -> {
            eq("rỗng", 0, SearchReplace.findAll(docOf("abc"), "").size());
        });
    }

    //  REPLACE
    private static void testReplace() {
        test("thay nhiều dòng, undo 1 lần khôi phục, redo áp dụng lại", () -> {
            TextDocument d = docOf("con mèo", "mèo con", "chó", "mèo mèo");
            LineNode[] nodes = {lineAt(d, 1), lineAt(d, 2), lineAt(d, 3), lineAt(d, 4)};
            LineNode cursor = lineAt(d, 3);
            d.setCursorNode(cursor);
            HistoryManager hm = new HistoryManager();

            String original = dump(d);
            CompositeCommand cmd = SearchReplace.prepareReplaceAll(d, "mèo", "cáo");
            yes("có thay đổi", cmd != null);
            eq("chưa sửa trực tiếp khi mới chuẩn bị", original, dump(d));

            hm.execute(cmd);
            String replaced = "con cáo|cáo con|chó|cáo cáo";
            eq("sau replace", replaced, dump(d));
            eq("1 bước lịch sử", 1, hm.undoSize());
            yes("con trỏ giữ nguyên", d.getCursorNode() == cursor);

            yes("undo", hm.undo());
            eq("sau 1 undo", original, dump(d));
            yes("con trỏ giữ nguyên sau undo", d.getCursorNode() == cursor);
            yes("không còn gì để undo", !hm.undo());

            yes("redo", hm.redo());
            eq("sau redo", replaced, dump(d));
            for (int i = 0; i < 4; i++) {
                yes("giữ nguyên nút " + i, lineAt(d, i + 1) == nodes[i]);
            }
        });
        test("không có gì để thay -> null", () -> {
            yes("null", SearchReplace.prepareReplaceAll(docOf("abc"), "zzz", "x") == null);
        });
        test("phân biệt hoa/thường khi thay", () -> {
            TextDocument d = docOf("Cat cat");
            CompositeCommand c = SearchReplace.prepareReplaceAll(d, "cat", "dog");
            c.execute();
            eq("chỉ thay cat", "Cat dog", dump(d));
        });
        test("replacement chứa target không lặp vô hạn", () -> {
            TextDocument d = docOf("a");
            SearchReplace.prepareReplaceAll(d, "a", "aa").execute();
            eq("một lượt", "aa", dump(d));
        });
        test("target rỗng bị từ chối", () -> {
            boolean threw = false;
            try {
                SearchReplace.prepareReplaceAll(docOf("a"), "", "x");
            } catch (IllegalArgumentException e) {
                threw = true;
            }
            yes("ném IllegalArgumentException", threw);
        });
        test("CompositeCommand từ chối danh sách null hoặc rỗng", () -> {
            boolean emptyThrew = false, nullThrew = false;
            try {
                new CompositeCommand(new ArrayList<>());
            } catch (IllegalArgumentException e) {
                emptyThrew = true;
            }
            try {
                new CompositeCommand(null);
            } catch (IllegalArgumentException e) {
                nullThrew = true;
            }
            yes("rỗng bị từ chối", emptyThrew);
            yes("null bị từ chối", nullThrew);
        });
        test("CompositeCommand.undo chạy ngược thứ tự", () -> {
            List<String> log = new ArrayList<>();
            List<EditCommand> kids = new ArrayList<>();
            for (String name : new String[]{"A", "B", "C"}) {
                kids.add(new EditCommand() {
                    @Override
                    public void execute() {
                        log.add("exec" + name);
                    }

                    @Override
                    public void undo() {
                        log.add("undo" + name);
                    }

                    @Override
                    public void redo() {
                        log.add("redo" + name);
                    }

                    @Override
                    public long estimatedBytes() {
                        return 10;
                    }
                });
            }
            CompositeCommand c = new CompositeCommand(kids);
            c.execute();
            c.undo();
            c.redo();
            eq("thứ tự", "[execA, execB, execC, undoC, undoB, undoA, redoA, redoB, redoC]", log.toString());
            eq("estimatedBytes = 3*10 + overhead + 3 tham chiếu", 30L + 48 + 24, c.estimatedBytes());
        });
    }

    //  FileHandler
    private static void testFileHandler() {
        test("lưu rồi mở lại file tiếng Việt UTF-8", () -> {
            Path dir = Files.createTempDirectory("lineeditor");
            Path f = dir.resolve("viet.txt");
            TextDocument d = docOf("Xin chào thế giới", "", "Tiếng Việt: ăâêôơư đ ÀÁẢÃẠ — ✓", "Dòng cuối");
            FileHandler.save(d, f);

            // Kiểm tra byte thực sự là UTF-8
            String raw = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
            eq("nội dung file", "Xin chào thế giới\n\nTiếng Việt: ăâêôơư đ ÀÁẢÃẠ — ✓\nDòng cuối\n", raw);

            TextDocument back = FileHandler.load(f);
            eq("nội dung mở lại", dump(d), dump(back));
            eq("số dòng", 4, back.size());
            yes("con trỏ ở dòng đầu", back.getCursorNode() == back.firstNode());
        });
        test("file rỗng -> văn bản rỗng, con trỏ null", () -> {
            Path f = Files.createTempFile("lineeditor", ".txt");
            TextDocument d = FileHandler.load(f);
            eq("số dòng", 0, d.size());
            yes("con trỏ null", d.getCursorNode() == null);
        });
        test("bỏ BOM ở đầu file", () -> {
            Path f = Files.createTempFile("lineeditor", ".txt");
            Files.write(f, "\uFEFFchào\nbạn\n".getBytes(StandardCharsets.UTF_8));
            eq("nội dung", "chào|bạn", dump(FileHandler.load(f)));
        });
        test("mở file không tồn tại giữ nguyên văn bản và lịch sử", () -> {
            TextDocument d = docOf("một", "hai");
            HistoryManager hm = new HistoryManager();
            edit(hm, d, lineAt(d, 1), "MỘT");
            LineNode cursor = d.getCursorNode();

            // Mô phỏng đúng quy trình của EditorController.OPEN
            TextDocument current = d;
            boolean failed = false;
            try {
                TextDocument loaded = FileHandler.load(Path.of("khong-ton-tai-" + System.nanoTime() + ".txt"));
                current = loaded;
                hm.clear();
            } catch (NoSuchFileException e) {
                failed = true;
            }
            yes("phải ném NoSuchFileException", failed);
            yes("vẫn là tài liệu cũ", current == d);
            eq("văn bản giữ nguyên", "MỘT|hai", dump(current));
            yes("con trỏ giữ nguyên", current.getCursorNode() == cursor);
            eq("lịch sử giữ nguyên", 1, hm.undoSize());
            yes("vẫn undo được", hm.undo());
            eq("sau undo", "một|hai", dump(d));
        });
        test("file sai UTF-8 bị từ chối, không trả về văn bản hỏng", () -> {
            Path f = Files.createTempFile("lineeditor", ".txt");
            Files.write(f, new byte[]{'a', '\n', (byte) 0xFF, (byte) 0xFE, '\n'});
            boolean threw = false;
            try {
                FileHandler.load(f);
            } catch (IOException e) {
                threw = true;
            }
            yes("ném IOException", threw);
        });
        test("mở thư mục bị từ chối", () -> {
            boolean threw = false;
            try {
                FileHandler.load(Files.createTempDirectory("lineeditor"));
            } catch (IOException e) {
                threw = true;
            }
            yes("ném IOException", threw);
        });
    }

    //  Insert / Delete / Edit
    private static void testCommands() {
        test("Insert vào văn bản rỗng: execute/undo/redo", () -> {
            TextDocument d = new TextDocument();
            InsertLineCommand c = new InsertLineCommand(d, "đầu tiên", false);
            c.execute();
            eq("sau execute", "đầu tiên", dump(d));
            LineNode n = d.getCursorNode();
            yes("con trỏ ở dòng mới", n != null && n == d.firstNode());
            c.undo();
            eq("sau undo", "", dump(d));
            yes("con trỏ về null", d.getCursorNode() == null);
            c.redo();
            eq("sau redo", "đầu tiên", dump(d));
            yes("cùng một nút", d.getCursorNode() == n);
        });
        test("Insert từ chối text null hoặc có ký tự xuống dòng", () -> {
            TextDocument d = docOf("a");
            for (String bad : new String[]{null, "x\ny", "x\ry", "x\r\ny", "\n"}) {
                boolean threw = false;
                try {
                    new InsertLineCommand(d, bad, false);
                } catch (IllegalArgumentException e) {
                    threw = true;
                }
                yes("phải từ chối " + (bad == null ? "null" : "\"" + bad.replace("\n", "\\n").replace("\r", "\\r") + "\""), threw);
            }
            eq("văn bản không đổi", "a", dump(d));
            new InsertLineCommand(d, "", false).execute(); // dòng rỗng vẫn hợp lệ
            eq("dòng rỗng hợp lệ", "a|", dump(d));
        });
        test("Insert trước dòng đầu và sau dòng cuối", () -> {
            TextDocument d = docOf("b", "c");
            d.setCursorNode(lineAt(d, 1));
            InsertLineCommand before = new InsertLineCommand(d, "a", true);
            before.execute();
            eq("chèn trước dòng đầu", "a|b|c", dump(d));
            d.setCursorNode(lineAt(d, 3));
            InsertLineCommand after = new InsertLineCommand(d, "d", false);
            after.execute();
            eq("chèn sau dòng cuối", "a|b|c|d", dump(d));
            after.undo();
            before.undo();
            eq("undo cả hai", "b|c", dump(d));
            before.redo();
            after.redo();
            eq("redo cả hai", "a|b|c|d", dump(d));
        });
        test("Delete dòng giữa/đầu/cuối rồi undo về đúng chỗ, đúng nút", () -> {
            TextDocument d = docOf("1", "2", "3");
            LineNode n1 = lineAt(d, 1), n2 = lineAt(d, 2), n3 = lineAt(d, 3);

            d.setCursorNode(n2);
            DeleteLineCommand del2 = new DeleteLineCommand(d, n2);
            del2.execute();
            eq("xóa giữa", "1|3", dump(d));
            yes("con trỏ sang dòng kế", d.getCursorNode() == n3);
            yes("nút bị tháo prev null", n2.getPrev() == null && n2.getNext() == null);

            DeleteLineCommand del3 = new DeleteLineCommand(d, n3);
            del3.execute();
            eq("xóa cuối", "1", dump(d));
            yes("con trỏ lùi về dòng trước", d.getCursorNode() == n1);

            DeleteLineCommand del1 = new DeleteLineCommand(d, n1);
            del1.execute();
            eq("xóa dòng cuối cùng còn lại", "", dump(d));
            yes("con trỏ null", d.getCursorNode() == null);

            del1.undo();
            del3.undo();
            del2.undo();
            eq("undo hết", "1|2|3", dump(d));
            yes("đúng nút cũ", lineAt(d, 1) == n1 && lineAt(d, 2) == n2 && lineAt(d, 3) == n3);
            yes("con trỏ về dòng 2 như lúc đầu", d.getCursorNode() == n2);

            del2.redo();
            eq("redo xóa dòng 2", "1|3", dump(d));
        });
        test("[hồi quy] xóa dòng 1 khi con trỏ ở dòng 3: con trỏ vẫn là nút dòng 3", () -> {
            TextDocument d = docOf("1", "2", "3");
            LineNode n1 = lineAt(d, 1), n3 = lineAt(d, 3);
            d.setCursorNode(n3);
            new DeleteLineCommand(d, n1).execute();
            eq("văn bản", "2|3", dump(d));
            yes("d.getCursorNode() vẫn là nút dòng 3", d.getCursorNode() == n3);
        });
        test("Delete dòng không phải dòng hiện tại: con trỏ đứng yên", () -> {
            TextDocument d = docOf("1", "2", "3");
            LineNode n1 = lineAt(d, 1), n3 = lineAt(d, 3);
            d.setCursorNode(n3);
            DeleteLineCommand c = new DeleteLineCommand(d, n1);
            c.execute();
            eq("sau xóa", "2|3", dump(d));
            yes("con trỏ vẫn ở dòng 3", d.getCursorNode() == n3);
            c.undo();
            eq("sau undo", "1|2|3", dump(d));
            yes("con trỏ vẫn ở dòng 3", d.getCursorNode() == n3);
            c.redo();
            yes("sau redo con trỏ vẫn ở dòng 3", d.getCursorNode() == n3);
        });
        test("Edit: execute/undo/redo và con trỏ", () -> {
            TextDocument d = docOf("x", "y");
            LineNode n2 = lineAt(d, 2);
            LineNode first = d.getCursorNode();
            EditLineCommand c = new EditLineCommand(d, n2, "Y!");
            c.execute();
            eq("sau execute", "x|Y!", dump(d));
            yes("con trỏ tới dòng sửa", d.getCursorNode() == n2);
            c.undo();
            eq("sau undo", "x|y", dump(d));
            yes("con trỏ về chỗ cũ", d.getCursorNode() == first);
            c.redo();
            eq("sau redo", "x|Y!", dump(d));
        });
        test("Edit từ chối newText null hoặc có ký tự xuống dòng, và node null", () -> {
            TextDocument d = docOf("a");
            for (String bad : new String[]{null, "x\ny", "x\ry", "\r\n"}) {
                boolean threw = false;
                try {
                    new EditLineCommand(d, lineAt(d, 1), bad);
                } catch (IllegalArgumentException e) {
                    threw = true;
                }
                yes("phải từ chối newText không hợp lệ", threw);
            }
            boolean nodeNull = false;
            try {
                new EditLineCommand(d, null, "x");
            } catch (IllegalArgumentException e) {
                nodeNull = true;
            }
            yes("node null bị từ chối", nodeNull);
            eq("văn bản không đổi", "a", dump(d));
            new EditLineCommand(d, lineAt(d, 1), "").execute(); // dòng rỗng vẫn hợp lệ
            eq("dòng rỗng hợp lệ", "", dump(d));
        });
        test("REPLACE từ chối replacement có xuống dòng, văn bản không bị đụng tới", () -> {
            TextDocument d = docOf("a b", "b");
            boolean threw = false;
            try {
                SearchReplace.prepareReplaceAll(d, "b", "x\ny");
            } catch (IllegalArgumentException e) {
                threw = true;
            }
            yes("ném IllegalArgumentException", threw);
            eq("văn bản giữ nguyên", "a b|b", dump(d));
        });
        test("Edit phát hiện nội dung lệch lịch sử", () -> {
            TextDocument d = docOf("x");
            EditLineCommand c = new EditLineCommand(d, lineAt(d, 1), "y");
            // Sửa nội dung trực tiếp qua LineList để mô phỏng lệch trạng thái lịch sử
            d.getLineList().set(1, "bị sửa lén");
            boolean threw = false;
            try {
                c.execute();
            } catch (IllegalStateException e) {
                threw = true;
            }
            yes("ném IllegalStateException", threw);
        });
        test("Insert/Delete/Edit xen kẽ undo hết rồi redo hết", () -> {
            TextDocument d = docOf("a", "b");
            HistoryManager hm = new HistoryManager();
            LineNode na = lineAt(d, 1);
            d.setCursorNode(na);
            hm.execute(new InsertLineCommand(d, "new", false)); // a|new|b
            edit(hm, d, d.getCursorNode(), "NEW");              // a|NEW|b
            hm.execute(new DeleteLineCommand(d, na));           // NEW|b
            eq("sau 3 lệnh", "NEW|b", dump(d));
            while (hm.undo()) {
                /* undo hết */
            }
            eq("undo hết", "a|b", dump(d));
            while (hm.redo()) {
                /* redo hết */
            }
            eq("redo hết", "NEW|b", dump(d));
        });
    }

    //  Gom nhóm
    private static void testGrouping() {
        test("GROUP ON: EDIT liên tiếp trên cùng dòng thành 1 bước", () -> {
            TextDocument d = docOf("a", "z");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "ab");
            edit(hm, d, n, "abc");
            edit(hm, d, n, "abcd");
            eq("chỉ 1 bước", 1, hm.undoSize());
            eq("nội dung", "abcd|z", dump(d));
            hm.undo();
            eq("1 undo về bản gốc", "a|z", dump(d));
            hm.redo();
            eq("1 redo tới bản cuối", "abcd|z", dump(d));
        });
        test("GROUP ON: khác dòng thì không gom", () -> {
            TextDocument d = docOf("a", "b");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            edit(hm, d, lineAt(d, 1), "A");
            edit(hm, d, lineAt(d, 2), "B");
            edit(hm, d, lineAt(d, 1), "AA");
            eq("3 bước riêng", 3, hm.undoSize());
        });
        test("GROUP OFF: không gom", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b");
            edit(hm, d, n, "c");
            eq("2 bước", 2, hm.undoSize());
        });
        test("lệnh khác xen giữa thì ngắt nhóm", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b");
            hm.execute(new InsertLineCommand(d, "mới", false));
            edit(hm, d, n, "c");
            eq("3 bước", 3, hm.undoSize());
        });
        test("undo ngắt nhóm; GROUP OFF->ON không gom vào lệnh cũ", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b"); // tạo lúc GROUP OFF
            hm.setGroupMode(true);
            edit(hm, d, n, "c"); // không được nhập vào "b" vì b không thuộc nhóm
            eq("2 bước", 2, hm.undoSize());
            edit(hm, d, n, "d"); // gom vào "c"
            eq("vẫn 2 bước", 2, hm.undoSize());
            hm.undo();
            eq("undo 1 lần về b", "b", dump(d));
            edit(hm, d, n, "e"); // sau undo là nhóm mới
            eq("undo 1 + lệnh mới", 2, hm.undoSize());
        });
        test("GROUP ON: A->B->A thì bỏ bước, không để lại Undo vô nghĩa", () -> {
            TextDocument d = docOf("A", "z");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "B");
            eq("đang có 1 bước", 1, hm.undoSize());
            edit(hm, d, n, "A");
            eq("văn bản về gốc", "A|z", dump(d));
            eq("không còn bước nào", 0, hm.undoSize());
            eq("dung lượng về 0", 0L, hm.usedBytes());
            yes("không undo được", !hm.undo());

            edit(hm, d, n, "C"); // nhóm mới sau khi bỏ
            eq("nhóm mới", 1, hm.undoSize());
            hm.undo();
            eq("undo về gốc", "A|z", dump(d));
        });
        test("GROUP ON: A->B->C->A cũng bỏ; lệnh trước đó vẫn còn", () -> {
            TextDocument d = docOf("A", "z");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            edit(hm, d, lineAt(d, 2), "Z"); // bước khác, không liên quan
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "B");
            edit(hm, d, n, "C");
            edit(hm, d, n, "A");
            eq("chỉ còn bước của dòng 2", 1, hm.undoSize());
            eq("dung lượng = đúng 1 bước", 52L, hm.usedBytes());
            hm.undo();
            eq("undo bước còn lại", "A|z", dump(d));
        });
        test("dung lượng cập nhật đúng khi gom", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setGroupMode(true);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "bb");
            edit(hm, d, n, "cccc");
            // một lệnh: oldText "a" (1) + newText "cccc" (4) = 5 ký tự -> 10 byte + 48
            eq("used", 58L, hm.usedBytes());
        });
    }

    // HISTORY LIMIT
    private static void testBudget() {
        // Mỗi edit chữ 1 ký tự -> 1 ký tự có kích thước 48 + 2*(1+1) = 52 byte.
        test("cắt từ đáy: giữ các bước mới nhất trong ngân sách", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(150); // chứa được 2 bước (104), 3 bước là 156 > 150
            LineNode n = lineAt(d, 1);
            for (String s : new String[]{"b", "c", "d", "e", "f"}) {
                edit(hm, d, n, s);
            }
            eq("còn 2 bước", 2, hm.undoSize());
            yes("trong ngân sách", hm.usedBytes() <= 150);
            yes("không cảnh báo", hm.lastWarning() == null);
            yes("undo 1", hm.undo());
            yes("undo 2", hm.undo());
            yes("hết lịch sử", !hm.undo());
            eq("chỉ về được 'd', các bước cũ đã bị bỏ", "d", dump(d));
        });
        test("UNLIMITED không cắt", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(60);
            hm.setUnlimited();
            LineNode n = lineAt(d, 1);
            for (int i = 0; i < 20; i++) {
                edit(hm, d, n, "x" + i);
            }
            eq("đủ 20 bước", 20, hm.undoSize());
        });
        test("CompositeCommand ở đáy bị bỏ nguyên cả khối", () -> {
            TextDocument d = docOf("foo1", "foo2", "bar");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(200);
            hm.execute(SearchReplace.prepareReplaceAll(d, "foo", "x")); // 48 + 2*8 + 2*60 = 184 byte
            eq("sau replace", "x1|x2|bar", dump(d));
            eq("1 bước", 1, hm.undoSize());
            edit(hm, d, lineAt(d, 3), "baz"); // +60 -> 244 > 200: bỏ composite
            eq("composite đã bị bỏ", 1, hm.undoSize());
            hm.undo();
            eq("chỉ hoàn tác EDIT, REPLACE không bị hoàn tác dở dang", "x1|x2|bar", dump(d));
        });
        test("lệnh đơn lẻ vượt ngân sách: xóa lịch sử cũ, giữ bước vừa làm, có cảnh báo", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(150);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b");
            edit(hm, d, n, "c");
            eq("2 bước nhỏ", 2, hm.undoSize());
            yes("chưa cảnh báo", hm.lastWarning() == null);

            String big = "x".repeat(100); // 48 + 2*(1+100) = 250 > 150
            edit(hm, d, n, big);
            eq("văn bản đã đổi", big, dump(d));
            eq("chỉ giữ bước vừa làm", 1, hm.undoSize());
            yes("có cảnh báo", hm.lastWarning() != null && !hm.lastWarning().isEmpty());
            eq("số bước cũ bị bỏ", 2, hm.lastDropped());
            yes("undo được bước vừa làm", hm.undo());
            eq("về 'c'", "c", dump(d));
            yes("không còn lịch sử cũ", !hm.undo());
        });
        test("lệnh lớn đầu tiên (chưa có lịch sử cũ) vẫn được giữ", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(100);
            edit(hm, d, lineAt(d, 1), "y".repeat(200));
            eq("giữ 1 bước", 1, hm.undoSize());
            yes("có cảnh báo", hm.lastWarning() != null);
            hm.undo();
            eq("undo về gốc", "a", dump(d));
        });
        test("đổi HISTORY LIMIT nhỏ hơn: cắt ngay lịch sử hiện có", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            LineNode n = lineAt(d, 1);
            for (String s : new String[]{"b", "c", "d", "e"}) {
                edit(hm, d, n, s);
            }
            eq("4 bước", 4, hm.undoSize());
            hm.setLimit(110); // chứa 2 bước (104)
            eq("còn 2 bước", 2, hm.undoSize());
            yes("trong ngân sách", hm.usedBytes() <= 110);
        });
        test("đổi LIMIT nhỏ: cắt undo hết rồi cắt Redo từ đáy, giữ Redo gần nhất", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            LineNode n = lineAt(d, 1);
            for (String s : new String[]{"b", "c", "d", "e"}) {
                edit(hm, d, n, s);
            }
            hm.undo(); // hoàn tác e
            hm.undo(); // hoàn tác d -> văn bản "c"; redo: d (gần nhất), e (xa nhất)
            eq("trước khi cắt", 2, hm.redoSize());
            hm.setLimit(60); // chỉ chứa 1 bước (52 byte)
            eq("undo đã bị cắt hết", 0, hm.undoSize());
            eq("redo chỉ còn 1 bước", 1, hm.redoSize());
            yes("trong ngân sách", hm.usedBytes() <= 60);
            yes("có cảnh báo", hm.lastWarning() != null);
            eq("số bước bị cắt", 3, hm.lastDropped()); // 2 undo + 1 redo
            yes("redo bước gần nhất", hm.redo());
            eq("redo ra 'd', không phải 'e'", "d", dump(d));
            yes("hết redo", !hm.redo());
        });
        test("[hồi quy] setLimit cắt MỘT PHẦN redoStack: giữ Redo gần nhất, bỏ Redo xa nhất", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b");
            edit(hm, d, n, "c");
            edit(hm, d, n, "d"); // 3 lệnh, mỗi lệnh 52 byte
            hm.undo(); // hoàn tác d
            hm.undo(); // hoàn tác c -> văn bản "b"; redo: c (gần nhất), d (xa nhất)
            eq("trước khi cắt: redo có 2 bước", 2, hm.redoSize());

            hm.setLimit(60); // chỉ đủ chứa 1 lệnh (52 byte)

            eq("redo còn đúng 1 bước", 1, hm.redoSize());
            yes("trong ngân sách", hm.usedBytes() <= 60);
            yes("bước Redo gần nhất còn", hm.redo());
            eq("redo ra 'c' (gần nhất), không phải 'd'", "c", dump(d));
            yes("bước Redo xa nhất (d) đã bị cắt", !hm.redo());
        });
        test("redoStack được tính vào ngân sách và bị xóa khi có lệnh mới", () -> {
            TextDocument d = docOf("a");
            HistoryManager hm = new HistoryManager();
            hm.setLimit(1000);
            LineNode n = lineAt(d, 1);
            edit(hm, d, n, "b");
            edit(hm, d, n, "c");
            hm.undo();
            eq("tổng vẫn tính cả redo", 104L, hm.usedBytes());
            edit(hm, d, n, "z");
            eq("redo cũ bị bỏ, trừ khỏi tổng", 104L, hm.usedBytes()); // b (52) + z (52)
            eq("redo rỗng", 0, hm.redoSize());
        });
    }
}