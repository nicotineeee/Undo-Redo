package editor.ds;

public interface MyStack<T> //Khai bao tham so kieu Generics
{
    void push(T value); //Day phan tu value len dinh ngan xep , khong duoc tra null 
    T pop(); //Lay va xoa phan tu o dinh ngan xep , rong -> tra null
    T peek(); //Chi doc phan tu o dinh ngan xep , rong -> tra null
    T peekBottom(); //Chi doc phan tu cu nhat , rong -> tra null
    T removeBottom(); //Lay va xoa phan tu o day ngan xep . rong -> tra null
    boolean isEmpty(); //True <-> size == 0
    int size(); 
    void clear();
}
