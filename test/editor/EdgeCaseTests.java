package test.editor;
import editor.ds.LineList;
import editor.ds.LineNode;
import editor.model.TextDocument;
public final class EdgeCaseTests{
    private static int passed = 0;
    private static int failed = 0;
    public static int[] runAll(){
        passed = 0;
        failed = 0;
        System.out.println("Kiểm thử trường hợp biên\n");
        testE01_NullTextRejected();
        testE02_CursorOnEmptyDocument();
        testE03_CursorAfterInsertAndEdit();
        testE04_CursorAfterDeleteCurrentLine();
        testE05_CursorAfterDeleteOtherLine();
        testE06_CursorMoveAtBoundaries();
        testE07_DetachAndReattachAtHeadAndTail();
        testE08_CrossDocumentNodeProtection();
        testE09_EditNodeTextMismatchThrows();

        System.out.println("Kết quả kiểm tra biên: Pass =: "+ passed + ", Fail = " + failed + "\n");
        return new int[]{passed, failed};
    }
    public static void main(String[] args){
        int[] result = runAll();
        if (result[1] > 0) {
            System.exit(1);
        }
    }
    // E01: Cấm truyền chuỗi null vào LineNode hoặc LineList.
    private static void testE01_NullTextRejected() {
        boolean threwNode = false;
        boolean threwInsert = false;
        try {
            new LineNode(null);
        } catch (IllegalArgumentException e) {
            threwNode = true;
        }
        try {
            LineList list = new LineList();
            list.insertAt(1, null);
        } catch (IllegalArgumentException e) {
            threwInsert = true;
        }
        check(threwNode && threwInsert, "E01 - Chan chuoi null khi tao nut va chen dong");
    }

    // E02: Tài liệu rỗng thì cursor = null, UP/DOWN trả về false, currentLineNumber = 0.
    private static void testE02_CursorOnEmptyDocument() {
        TextDocument doc = new TextDocument();
        check(doc.isEmpty()
                        && doc.getCursorNode() == null
                        && doc.currentLine() == null
                        && doc.currentLineNumber() == 0
                        && !doc.moveUp()
                        && !doc.moveDown(),
                "E02 - Con tro tren tai lieu rong (cursor = null)");
    }

    // E03: Sau khi chèn hoặc sửa dòng, con trỏ tự động nhảy tới đúng dòng vừa thao tác.
    private static void testE03_CursorAfterInsertAndEdit() {
        TextDocument doc = new TextDocument();
        LineNode n1 = new LineNode("Dong 1");
        LineNode[] a1 = doc.getInsertAnchors(1);
        doc.insertExistingNode(n1, a1[0], a1[1], n1);

        LineNode n2 = new LineNode("Dong 2");
        LineNode[] a2 = doc.getInsertAnchors(2);
        doc.insertExistingNode(n2, a2[0], a2[1], n2);

        // Chèn vào giữa (vị trí 2) -> con trỏ phải đứng ở dòng 2 vừa chèn.
        LineNode nMid = new LineNode("Chen Giua");
        LineNode[] aMid = doc.getInsertAnchors(2);
        doc.insertExistingNode(nMid, aMid[0], aMid[1], nMid);
        boolean afterInsertOk = (doc.getCursorNode() == nMid && doc.currentLineNumber() == 2);

        // Sửa dòng 1 -> con trỏ phải nhảy lên dòng 1.
        doc.replaceNodeText(n1, "Dong 1", "Dong 1 Da Sua");
        boolean afterEditOk = (doc.getCursorNode() == n1 && doc.currentLineNumber() == 1);

        doc.getLineList().verifyInvariants();
        check(afterInsertOk && afterEditOk, "E03 - Con tro nhay dung dong vua chen va vua sua");
    }

    // E04: Xóa dòng con trỏ đang đứng: ưu tiên xuống dòng dưới; nếu xóa dòng cuối thì lùi lên dòng trên; rỗng thì null.
    private static void testE04_CursorAfterDeleteCurrentLine() {
        TextDocument doc = new TextDocument();
        LineNode n1 = new LineNode("A");
        LineNode n2 = new LineNode("B");
        LineNode n3 = new LineNode("C");
        LineNode[] a1 = doc.getInsertAnchors(1);
        doc.insertExistingNode(n1, a1[0], a1[1], n1);
        LineNode[] a2 = doc.getInsertAnchors(2);
        doc.insertExistingNode(n2, a2[0], a2[1], n2);
        LineNode[] a3 = doc.getInsertAnchors(3);
        doc.insertExistingNode(n3, a3[0], a3[1], n3);

        // Đưa con trỏ về dòng 2 (B) rồi xóa B -> con trỏ phải chuyển xuống C (dòng 2 mới).
        doc.gotoLine(2);
        LineNode nextCursor1 = doc.computeCursorAfterDelete(n2);
        doc.removeExistingNode(n2, nextCursor1);
        boolean moveDownOnDelete = (doc.getCursorNode() == n3 && doc.currentLineNumber() == 2);

        // Đang đứng ở dòng cuối (C), xóa C -> con trỏ phải lùi lên A (dòng 1).
        LineNode nextCursor2 = doc.computeCursorAfterDelete(n3);
        doc.removeExistingNode(n3, nextCursor2);
        boolean moveUpOnDeleteLast = (doc.getCursorNode() == n1 && doc.currentLineNumber() == 1);

        // Xóa nốt dòng duy nhất A -> con trỏ trở về null.
        LineNode nextCursor3 = doc.computeCursorAfterDelete(n1);
        doc.removeExistingNode(n1, nextCursor3);
        boolean nullOnDeleteOnly = (doc.isEmpty() && doc.getCursorNode() == null);

        doc.getLineList().verifyInvariants();
        check(moveDownOnDelete && moveUpOnDeleteLast && nullOnDeleteOnly,
                "E04 - Quy tac chuyen con tro khi xoa chinh dong dang dung");
    }

    // E05: Xóa dòng KHÁC với dòng con trỏ đang đứng -> con trỏ giữ nguyên nút cũ.
    private static void testE05_CursorAfterDeleteOtherLine() {
        TextDocument doc = new TextDocument();
        LineNode n1 = new LineNode("Dong 1");
        LineNode n2 = new LineNode("Dong 2");
        LineNode n3 = new LineNode("Dong 3");
        doc.insertExistingNode(n1, doc.getInsertAnchors(1)[0], doc.getInsertAnchors(1)[1], n1);
        doc.insertExistingNode(n2, doc.getInsertAnchors(2)[0], doc.getInsertAnchors(2)[1], n2);
        doc.insertExistingNode(n3, doc.getInsertAnchors(3)[0], doc.getInsertAnchors(3)[1], n3);

        // Đặt con trỏ ở dòng 3 (n3), sau đó xóa dòng 1 (n1).
        doc.gotoLine(3);
        LineNode cursorAfter = doc.computeCursorAfterDelete(n1);
        doc.removeExistingNode(n1, cursorAfter);

        doc.getLineList().verifyInvariants();
        // Con trỏ vẫn phải trỏ vào n3, lúc này số thứ tự hiển thị của n3 giảm từ 3 xuống 2.
        check(doc.getCursorNode() == n3 && doc.currentLineNumber() == 2,
                "E05 - Con tro giu nguyen nut cu khi xoa dong khac");
    }

    // E06: Di chuyển con trỏ ở biên (UP ở dòng 1, DOWN ở dòng cuối, GOTO sai phạm vi).
    private static void testE06_CursorMoveAtBoundaries() {
        TextDocument doc = new TextDocument();
        LineNode n1 = new LineNode("Dau");
        LineNode n2 = new LineNode("Cuoi");
        doc.insertExistingNode(n1, doc.getInsertAnchors(1)[0], doc.getInsertAnchors(1)[1], n1);
        doc.insertExistingNode(n2, doc.getInsertAnchors(2)[0], doc.getInsertAnchors(2)[1], n2);

        // Con trỏ đang ở dòng 2 (cuối) -> moveDown() phải trả về false.
        boolean downAtEnd = doc.moveDown();
        // moveUp() đưa lên dòng 1 -> trả về true.
        boolean upToStart = doc.moveUp();
        // Đang ở dòng 1 -> moveUp() tiếp phải trả về false.
        boolean upAtStart = doc.moveUp();

        boolean gotoInvalid = false;
        try {
            doc.gotoLine(99);
        } catch (IndexOutOfBoundsException e) {
            gotoInvalid = true;
        }

        check(!downAtEnd && upToStart && !upAtStart && gotoInvalid && doc.getCursorNode() == n1,
                "E06 - Di chuyen con tro tai bien dau/cuoi va GOTO sai");
    }

    // E07: Xóa sát cột mốc HEAD (dòng 1) và TAIL (dòng cuối) rồi nối lại đúng chỗ cũ.
    private static void testE07_DetachAndReattachAtHeadAndTail() {
        LineList list = new LineList();
        LineNode first = list.insertAt(1, "First");
        LineNode last = list.insertAt(2, "Last");

        // Tháo sát HEAD và nối lại.
        LineNode leftFirst = list.prevNeighbor(first);
        LineNode rightFirst = list.nextNeighbor(first);
        list.detach(first);
        list.attachBetween(first, leftFirst, rightFirst);
        list.verifyInvariants();

        // Tháo sát TAIL và nối lại.
        LineNode leftLast = list.prevNeighbor(last);
        LineNode rightLast = list.nextNeighbor(last);
        list.detach(last);
        list.attachBetween(last, leftLast, rightLast);
        list.verifyInvariants();

        check(list.nodeAt(1) == first && list.nodeAt(2) == last,
                "E07 - Thao va noi lai nut sat cot moc HEAD va TAIL");
    }

    // E08: Chống nối nhầm nút của tài liệu cũ vào tài liệu mới sau khi mở file khác (OPEN).
    private static void testE08_CrossDocumentNodeProtection() {
        TextDocument doc1 = new TextDocument();
        LineNode foreignNode = new LineNode("Nut cua doc 1");
        doc1.insertExistingNode(foreignNode, doc1.getInsertAnchors(1)[0], doc1.getInsertAnchors(1)[1], foreignNode);

        TextDocument doc2 = new TextDocument();
        boolean rejected = false;
        try {
            // Cố tình sửa một nút thuộc doc1 trên doc2 -> phải bị chặn ngay!
            doc2.replaceNodeText(foreignNode, "Nut cua doc 1", "Hack");
        } catch (IllegalStateException e) {
            rejected = true;
        }
        check(rejected, "E08 - Chan thao tac nham nut cua tai lieu khac");
    }

    // E09: EditLineCommand kỳ vọng chuỗi cũ khác với chuỗi thực tế trong nút -> báo lỗi chống lệch lịch sử.
    private static void testE09_EditNodeTextMismatchThrows() {
        TextDocument doc = new TextDocument();
        LineNode node = new LineNode("Java");
        doc.insertExistingNode(node, doc.getInsertAnchors(1)[0], doc.getInsertAnchors(1)[1], node);

        boolean rejected = false;
        try {
            doc.replaceNodeText(node, "Python", "C++");
        } catch (IllegalStateException e) {
            rejected = true;
        }
        check(rejected && "Java".equals(node.getText()),
                "E09 - Phat hien lech noi dung cu khi sua dong");
    }

    // Hàm tiện ích kiểm tra điều kiện và in [PASS] / [FAIL].
    private static void check(boolean condition, String testName) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + testName);
        } else {
            failed++;
            System.out.println("[FAIL] " + testName);
        }
    }
}