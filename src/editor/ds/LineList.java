package editor.ds; // Khai báo file nằm trong package editor.ds (Data Structures)

public final class LineList { // Khai báo class LineList quản lý danh sách liên kết kép các dòng văn bản

    private final LineNode head; // Nút canh đầu danh sách (cột mốc mở đầu HEAD). Không chứa dữ liệu người dùng, giúp chèn/xóa dòng 1 không bị lỗi null.
    private final LineNode tail; // Nút canh cuối danh sách (cột mốc kết thúc TAIL). Không chứa dữ liệu người dùng, giúp chèn/xóa dòng cuối dễ dàng.
    private int size; // Biến đếm tổng số dòng văn bản thực sự đang có (KHÔNG tính 2 nút canh head và tail).

    public LineList() { // Hàm khởi tạo danh sách văn bản rỗng ban đầu
        this.head = new LineNode(""); // Tạo node head với chuỗi rỗng giả
        this.tail = new LineNode(""); // Tạo node tail với chuỗi rỗng giả
        this.head.owner = this; // Đánh dấu head thuộc sở hữu của danh sách này
        this.tail.owner = this; // Đánh dấu tail thuộc sở hữu của danh sách này
        this.head.next = this.tail; // Khi danh sách rỗng thì head nối thẳng tới tail
        this.tail.prev = this.head; // Và tail nối ngược thẳng về head
        this.size = 0; // Số dòng ban đầu = 0
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public LineNode headSentinel() {
        return head;
    }

    public LineNode tailSentinel() {
        return tail;
    }

    public LineNode firstNode() {
        return isEmpty() ? null : head.next;
    }

    public LineNode lastNode() {
        return isEmpty() ? null : tail.prev;
    }

    public LineNode nextDataNode(LineNode node) {
        validateMemberNode(node);
        return (node.next == tail) ? null : node.next;
    }

    public LineNode prevDataNode(LineNode node) {
        validateMemberNode(node);
        return (node.prev == head) ? null : node.prev;
    }

    public LineNode prevNeighbor(LineNode node) {
        validateMemberNode(node);
        return node.prev;
    }

    public LineNode nextNeighbor(LineNode node) {
        validateMemberNode(node);
        return node.next;
    }

    public boolean containsNode(LineNode node) {
        return node != null && node != head && node != tail && node.owner == this;
    }

    public boolean isValidAnchor(LineNode node) {
        return node != null && node.owner == this;
    }

    public LineNode nodeAt(int position) {
    
        if (position < 1 || position > size) {
            throw new IndexOutOfBoundsException("Vị trí dòng không hợp lệ: " + position + " (size=" + size + ")");
        }
        if (position <= size / 2) {
            LineNode current = head.next;
            for (int i = 1; i < position; i++) {
                current = current.next;
            }
            return current;
        } else {
            LineNode current = tail.prev;
            for (int i = size; i > position; i--) {
                current = current.prev;
            }
            return current;
        }
    }

    public String get(int position) {
        return nodeAt(position).getText();
    }

    public LineNode insertAt(int position, String text) {
        if (position < 1 || position > size + 1) {
            throw new IndexOutOfBoundsException("Vị trí chèn không hợp lệ: " + position);
        }
        LineNode newNode = new LineNode(text);
        LineNode right = (position == size + 1) ? tail : nodeAt(position);
        LineNode left = right.prev;
        attachBetween(newNode, left, right);
        return newNode;
    }

    public String removeAt(int position) {
        LineNode target = nodeAt(position);
        String removedText = target.getText();
        detach(target);
        return removedText;
    }

    public void set(int position, String text) {
        LineNode target = nodeAt(position);
        target.setText(text);
    }

    public void setNodeText(LineNode node, String newText) {
        validateMemberNode(node);
        node.setText(newText);
    }

    public void detach(LineNode node) {
        validateMemberNode(node);
        LineNode left = node.prev;
        LineNode right = node.next;
        left.next = right;
        right.prev = left;
        node.prev = null;
        node.next = null;
        node.owner = null;
        size--;
    }

    public void attachBetween(LineNode node, LineNode left, LineNode right) {
        if (node == null || node == head || node == tail) {
            throw new IllegalArgumentException("Node cần nối không hợp lệ");
        }

        if (node.owner != null || node.prev != null || node.next != null) {
            throw new IllegalStateException("Node đang nằm trong danh sách khác hoặc chưa được tháo rời");
        }
        if (!isValidAnchor(left) || !isValidAnchor(right)) {
            throw new IllegalStateException("2 node hàng xóm không thuộc tài liệu hiện tại");
        }
        if (left.next != right || right.prev != left) {
            throw new IllegalStateException("2 node hàng xóm không còn liền kề nhau");
        }
        node.prev = left;
        node.next = right;
        left.next = node;
        right.prev = node;
        node.owner = this;
        size++;
    }

    public int indexOfNode(LineNode target) {
        if (!containsNode(target)) {
            return -1; // Node không thuộc danh sách này
        }
        int index = 1;
        LineNode current = head.next;
        while (current != tail) {
            if (current == target) {
                return index;
            }
            current = current.next;
            index++;
        }
        return -1; // Không tìm thấy node trong danh sách
    }

    public void verifyInvariants() {
        if (size < 0) {
            throw new IllegalStateException("Bất biến vi phạm: size < 0");
        }
        if (head.next == null || tail.prev == null) {
            throw new IllegalStateException("Bất biến vi phạm: head.next hoặc tail.prev là null");
        }
        if (size == 0 && (head.next != tail || tail.prev != head)) {
            throw new IllegalStateException("Bất biến vi phạm: danh sách rỗng nhưng head/tail không liên kết đúng");
        }
        int count = 0;
        LineNode current = head;
        while (current != tail) {
            LineNode nextNode = current.next;
            if (nextNode == null || nextNode.prev != current) {
                throw new IllegalStateException("Bất biến vi phạm: Liên kết next/prev không nhất quán (đối xứng)");
            }
            if (nextNode != tail) {
                if (nextNode.owner != this) {
                    throw new IllegalStateException("Bất biến vi phạm: Node dữ liệu sai nhãn owner");
                }
    
                count++;
                if (count > size) {
                    throw new IllegalStateException("Bất biến vi phạm: Phát hiện vòng lặp trong danh sách");
                }
            }
            current = nextNode;
        }
        if (count != size) {
            throw new IllegalStateException("Bất biến vi phạm: Số node duyệt được (" + count + ") != size (" + size + ")");
        }
    }

    private void validateMemberNode(LineNode node) {
        if (!containsNode(node)) {
            throw new IllegalStateException("Node không thuộc danh sách này hoặc là node không tồn tại");
        }
    }
}