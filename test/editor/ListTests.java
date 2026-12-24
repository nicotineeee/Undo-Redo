package test.editor;
import editor.ds.LineList;
import editor.ds.LineNode;
public final class ListTests{
    private static int passed = 0;
    private static int failed = 0;
    public static int[] runAll(){
        passed = 0;
        failed = 0;
        System.out.println("Kiểm thử danh sách liên kết kép(LineTests)");
        // Gọi lần lượt 12 ca kiểm thử từ L01 đến L12.
        testL01_EmptyList();
        testL02_InsertFirstLine();
        testL03_InsertAtHead();
        testL04_InsertInMiddle();
        testL05_InsertAtTail();
        testL06_RemoveHead();
        testL07_RemoveMiddle();
        testL08_RemoveTail();
        testL09_RemoveOnlyLine();
        testL10_InvalidPositionThrows();
        testL11_ForwardAndBackwardTraversal();
        testL12_DetachAndReattachNode();
        
        System.out.println("Kết quả pass: " + passed + ", fail: " + failed+ "\n");
        return new int[] {passed, failed};
    }
    public static void main (String[] args){
        int[] result = runAll();
        if ((result[1]) > 0) {
            System.exit(1);
        }
    }
    // L01: Kiểm tra danh sách mới tạo phải rỗng, size = 0 và toàn vẹn bất biến.
    private static void testL01_EmptyList() {
        LineList list = new LineList();
        list.verifyInvariants();
        check(list.isEmpty() && list.size() == 0 && list.firstNode() == null && list.lastNode() == null,
                "L01 - Danh sach khoi tao rong (size = 0)");
    }

    // L02: Chèn dòng đầu tiên vào danh sách rỗng -> có đúng 1 nút.
    private static void testL02_InsertFirstLine() {
        LineList list = new LineList();
        list.insertAt(1, "Hello");
        list.verifyInvariants();
        check(list.size() == 1 && "Hello".equals(list.get(1)),
                "L02 - Chen dong dau tien vao danh sach rong");
    }

    // L03: Chèn vào đầu danh sách đang có dữ liệu (vị trí 1) -> đẩy các dòng cũ lùi lại đúng thứ tự.
    private static void testL03_InsertAtHead() {
        LineList list = new LineList();
        list.insertAt(1, "B");
        list.insertAt(1, "A");
        list.verifyInvariants();
        check(list.size() == 2 && "A".equals(list.get(1)) && "B".equals(list.get(2)),
                "L03 - Chen vao dau danh sach (position = 1)");
    }

    // L04: Chèn vào giữa danh sách -> kiểm tra liên kết prev/next đối xứng.
    private static void testL04_InsertInMiddle() {
        LineList list = new LineList();
        list.insertAt(1, "A");
        list.insertAt(2, "C");
        list.insertAt(2, "B");
        list.verifyInvariants();
        check(list.size() == 3 && "A".equals(list.get(1)) && "B".equals(list.get(2)) && "C".equals(list.get(3)),
                "L04 - Chen vao giua danh sach (A <-> B <-> C)");
    }

    // L05: Chèn vào cuối danh sách (position = size + 1) -> nối sát nút canh tail.
    private static void testL05_InsertAtTail() {
        LineList list = new LineList();
        list.insertAt(1, "Dong 1");
        list.insertAt(2, "Dong 2");
        list.insertAt(3, "Dong 3");
        list.verifyInvariants();
        check(list.size() == 3 && "Dong 3".equals(list.lastNode().getText()),
                "L05 - Chen vao cuoi danh sach (position = size + 1)");
    }

    // L06: Xóa dòng đầu tiên -> dòng thứ 2 trở thành dòng 1 mới.
    private static void testL06_RemoveHead() {
        LineList list = new LineList();
        list.insertAt(1, "A");
        list.insertAt(2, "B");
        list.insertAt(3, "C");
        String removed = list.removeAt(1);
        list.verifyInvariants();
        check("A".equals(removed) && list.size() == 2 && "B".equals(list.get(1)),
                "L06 - Xoa dong dau tien (position = 1)");
    }

    // L07: Xóa dòng ở giữa -> hai dòng hai bên tự nối thẳng với nhau.
    private static void testL07_RemoveMiddle() {
        LineList list = new LineList();
        list.insertAt(1, "A");
        list.insertAt(2, "B");
        list.insertAt(3, "C");
        String removed = list.removeAt(2);
        list.verifyInvariants();
        check("B".equals(removed) && list.size() == 2 && "A".equals(list.get(1)) && "C".equals(list.get(2)),
                "L07 - Xoa dong o giua (position = 2)");
    }

    // L08: Xóa dòng cuối cùng -> dòng áp chót nối sát tail.
    private static void testL08_RemoveTail() {
        LineList list = new LineList();
        list.insertAt(1, "A");
        list.insertAt(2, "B");
        list.insertAt(3, "C");
        String removed = list.removeAt(3);
        list.verifyInvariants();
        check("C".equals(removed) && list.size() == 2 && "B".equals(list.lastNode().getText()),
                "L08 - Xoa dong cuoi cung (position = size)");
    }

    // L09: Xóa dòng duy nhất còn lại -> danh sách trở về rỗng hoàn toàn.
    private static void testL09_RemoveOnlyLine() {
        LineList list = new LineList();
        list.insertAt(1, "Duy nhat");
        String removed = list.removeAt(1);
        list.verifyInvariants();
        check("Duy nhat".equals(removed) && list.isEmpty() && list.size() == 0,
                "L09 - Xoa dong duy nhat -> danh sach rong");
    }

    // L10: Truy cập hoặc chèn/xóa sai số dòng (<= 0 hoặc > size) -> phải ném IndexOutOfBoundsException.
    private static void testL10_InvalidPositionThrows() {
        LineList list = new LineList();
        list.insertAt(1, "A");
        boolean threwGetZero = false;
        boolean threwGetOut = false;
        boolean threwInsertOut = false;
        try {
            list.get(0);
        } catch (IndexOutOfBoundsException e) {
            threwGetZero = true;
        }
        try {
            list.get(2);
        } catch (IndexOutOfBoundsException e) {
            threwGetOut = true;
        }
        try {
            list.insertAt(3, "Sai");
        } catch (IndexOutOfBoundsException e) {
            threwInsertOut = true;
        }
        list.verifyInvariants();
        check(threwGetZero && threwGetOut && threwInsertOut,
                "L10 - Bao loi khi so dong <= 0 hoac vuot qua size");
    }

    // L11: Duyệt xuôi từ đầu đến cuối và duyệt ngược từ cuối về đầu phải khớp nhau hoàn toàn.
    private static void testL11_ForwardAndBackwardTraversal() {
        LineList list = new LineList();
        list.insertAt(1, "Mot");
        list.insertAt(2, "Hai");
        list.insertAt(3, "Ba");
        list.insertAt(4, "Bon");

        // Duyệt xuôi ghép chuỗi.
        StringBuilder forward = new StringBuilder();
        LineNode cur = list.firstNode();
        while (cur != null) {
            forward.append(cur.getText()).append(",");
            cur = list.nextDataNode(cur);
        }

        // Duyệt ngược ghép chuỗi.
        StringBuilder backward = new StringBuilder();
        cur = list.lastNode();
        while (cur != null) {
            backward.append(cur.getText()).append(",");
            cur = list.prevDataNode(cur);
        }

        list.verifyInvariants();
        check("Mot,Hai,Ba,Bon,".equals(forward.toString()) && "Bon,Ba,Hai,Mot,".equals(backward.toString()),
                "L11 - Duyet xuoi va duyet nguoc hai chieu khop nhau");
    }

    // L12: Tháo rời một nút (detach) rồi nối lại đúng chỗ cũ (attachBetween) mô phỏng thao tác Undo Delete.
    private static void testL12_DetachAndReattachNode() {
        LineList list = new LineList();
        LineNode nodeA = list.insertAt(1, "A");
        LineNode nodeB = list.insertAt(2, "B");
        LineNode nodeC = list.insertAt(3, "C");

        // Lưu hai hàng xóm của B trước khi tháo.
        LineNode left = list.prevNeighbor(nodeB);
        LineNode right = list.nextNeighbor(nodeB);

        // Tháo B khỏi danh sách -> chỉ còn A <-> C.
        list.detach(nodeB);
        list.verifyInvariants();
        boolean afterDetachOk = (list.size() == 2 && nodeB.getPrev() == null && nodeB.getNext() == null);

        // Nối lại B vào đúng giữa A và C -> khôi phục A <-> B <-> C.
        list.attachBetween(nodeB, left, right);
        list.verifyInvariants();
        boolean afterReattachOk = (list.size() == 3 && list.nodeAt(1) == nodeA && list.nodeAt(2) == nodeB && list.nodeAt(3) == nodeC);

        check(afterDetachOk && afterReattachOk,
                "L12 - Thao roi nut va noi lai dung vi tri cu (Undo Delete)");
    }

    // Hàm tiện ích kiểm tra điều kiện đúng/sai và in [PASS] hoặc [FAIL].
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
