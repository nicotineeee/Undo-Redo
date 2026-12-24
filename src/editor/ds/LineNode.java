package editor.ds; //packege editor.ds;(Data structure)

public final class LineNode { // Khai báo class LineNode, final là không cho class khác kế thừa bừa tránh làm hỏng cấu trúc Node
    private String text; // Biến lưu nội dung chữ của dòng văn bản, private để bên ngoài không tự ý sửa chữ mà không qua kiểm soát
    LineNode prev;//tham chiếu trỏ tới nút đứng ngay trước nút này,(ko ghi public/private) vì chỉ các class trong cùng editor.ds ,mới nối được vào 
    LineNode next;//tham chiếu trỏ tới nút đứng ngay phía sau nút này
    LineList owner;//đánh dấu node này thuộc danh sách LineList nào, nếu owner = null thì node nằm rời bên ngoài(hoặc chưa chèn or bị xóa/Undo)
    public LineNode(String text) {//Constructor: tạo ra dòng mới từ chuỗi văn bản truyền vào
        if(text == null) { //throw ngoại lệ báo tham số không hợp lệ để ko bị lỗi NPE về sau
            throw new IllegalArgumentException("Nội dung dòng không được phép null");
        }
        this.text = text; //gán nội dung chuỗi hợp lệ vào biến text tại node này
        this.prev = null;// mới tạo nên gắn tạm vào null
        this.next = null;//sau cũng là null
        this.owner = null;//chưa thuộc về danh sách nào nên owner là null 
    }
    public String getText() {// hàm công khai cho phép xem nút đứng ngay trước (dùng khi duyệt)
        return text;// trả về tham chiếu node phía trước
    }
    public LineNode getNext(){//hàm công khai cho phép xem nút đứng ngay sau (dùng khi duyệt)
        return next;// trả về tham chiếu node phía sau
    }
        public LineNode getPrev(){//hàm công khai cho phép xem nút đứng ngay trước (dùng khi duyệt)
        return prev;// trả về tham chiếu node phía trước
    }
    void setText(String text) {//hàm nội bộ chỉ LineList gọi được để thay đổi nội dung chữ khi thực hiện lệnh EDIT.
        if(text == null) {// kiểm tra nếu chuỗi mới là null thì chặn ngay
            throw new IllegalArgumentException("Nội dung dòng không được phép null");
        }
        this.text = text;// update nội dung chữ mới cho node
    }
}
