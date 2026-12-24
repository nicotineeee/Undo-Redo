package test.editor;

import editor.ds.LinkedStack;
import editor.ds.MyStack;

public class StackTests {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        if (!runAll()) {
            System.exit(1);
        }
    }

    public static boolean runAll() {
        passed = 0;
        failed = 0;

        testEmptyInitially();
        testPushSingle();
        testPushMultipleAndLifoPop();
        testPeekDoesNotRemove();
        testPopEmptyReturnsNull();
        testClearAndReuse();
        testRemoveBottomMultiple();
        testRemoveBottomSingle();
        testSizeConsistency();
        testPushNullThrows();

        System.out.println("Kiểm thử StackTests: " + passed + " đạt, " + failed + " thất bại");
        return failed == 0;
    }

    private static void testEmptyInitially() {
        MyStack<String> s = new LinkedStack<>();
        check(s.isEmpty() && s.size() == 0, "S01 ngăn xếp rỗng ban đầu");
        check(s.peek() == null && s.peekBottom() == null && s.removeBottom() == null,"S01 peek/peekBottom/removeBottom khi rỗng");
    }

    private static void testPushSingle() {
        MyStack<String> s = new LinkedStack<>();
        s.push("A");
        check(!s.isEmpty() && s.size() == 1, "S02 kích thước sau khi push một phần tử");
        check("A".equals(s.peek()) && "A".equals(s.peekBottom()),"S02 đỉnh và đáy cùng trỏ một phần tử");
    }

    private static void testPushMultipleAndLifoPop() {
        MyStack<String> s = new LinkedStack<>();
        s.push("A");
        s.push("B");
        s.push("C");
        check("C".equals(s.pop()) && "B".equals(s.pop()) && "A".equals(s.pop()),"S03/S04 thứ tự LIFO khi pop");
        check(s.isEmpty(), "S04 rỗng sau khi pop hết");
    }

    private static void testPeekDoesNotRemove() {
        MyStack<String> s = new LinkedStack<>();
        s.push("X");
        s.push("Y");
        check("Y".equals(s.peek()) && "X".equals(s.peekBottom()) && s.size() == 2,"S05 peek và peekBottom không làm đổi kích thước");
    }

    private static void testPopEmptyReturnsNull() {
        MyStack<String> s = new LinkedStack<>();
        s.push("A");
        s.pop();
        check(s.pop() == null && s.size() == 0, "S06 pop khi rỗng trả về null");
    }

    private static void testClearAndReuse() {
        MyStack<Integer> s = new LinkedStack<>();
        s.push(1);
        s.push(2);
        s.clear();
        check(s.isEmpty() && s.peek() == null && s.peekBottom() == null,"S07 clear đưa ngăn xếp về rỗng");
        s.push(9);
        check(s.size() == 1 && Integer.valueOf(9).equals(s.pop()),"S07 dùng lại bình thường sau khi clear");
    }

    private static void testRemoveBottomMultiple() {
        MyStack<String> s = new LinkedStack<>();
        s.push("A");
        s.push("B");
        s.push("C");
        check("A".equals(s.removeBottom()), "S08 removeBottom trả về phần tử cũ nhất");
        check(s.size() == 2 && "B".equals(s.peekBottom()) && "C".equals(s.peek()),"S08 cập nhật đúng đỉnh và đáy");
        check("C".equals(s.pop()) && "B".equals(s.pop()) && s.isEmpty(),"S08 các phần tử còn lại giữ đúng LIFO");
    }

    private static void testRemoveBottomSingle() {
        MyStack<String> s = new LinkedStack<>();
        s.push("Only");
        check("Only".equals(s.removeBottom()), "S09 removeBottom khi chỉ có một phần tử");
        check(s.isEmpty() && s.peek() == null && s.peekBottom() == null,"S09 cả hai đầu đều về null");
        s.push("Again");
        check("Again".equals(s.pop()), "S09 push/pop bình thường sau khi về rỗng");
    }

    private static void testSizeConsistency() {
        MyStack<Integer> s = new LinkedStack<>();
        s.push(1);
        s.push(2);
        s.removeBottom();
        s.push(3);
        s.pop();
        s.push(4);
        check(s.size() == 2 && Integer.valueOf(2).equals(s.peekBottom()) && Integer.valueOf(4).equals(s.peek()),"S10 kích thước và hai đầu sau nhiều thao tác trộn lẫn");
    }

    private static void testPushNullThrows() {
        MyStack<String> s = new LinkedStack<>();
        boolean threw = false;
        try {
            s.push(null);
        } catch (IllegalArgumentException e) {
            threw = true;
        }
        check(threw && s.isEmpty(), "S11 push null ném ngoại lệ và giữ nguyên ngăn xếp");
    }

    private static void check(boolean condition, String label) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("THẤT BẠI: " + label);
        }
    }
}

