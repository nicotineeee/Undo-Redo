package editor.ds;

public class LinkedStack<T> implements MyStack<T> 
{
    private static final class Node<E>
    {
        E value; //Du lieu luu trong nut
        Node<E> prev; //Con tro tro toi nut nam ngay ben duoi
        Node<E> next; //Con tro tro toi nut nam ngay ben tren

        Node(E value)
        {
            this.value = value;
        }
    }
    
    private Node<T> bottom; //Con tro giu nut day
    private Node<T> top; //Con tro giu nut dinh
    private int size;

    @Override
    public void push(T value)
    {
        if(value == null)
        {
            throw new IllegalArgumentException("Stack value can not be null");
        }
        Node<T> node = new Node<>(value);
        if(top == null)
        {
            top = node;
            bottom = node;
        }
        else{
            node.prev = top; //Noi chieu nguoc: nut moi tro nguoc ve dinh cu
            top.next = node; //Noi chieu xuoi: nut dinh cu tro len nut moi
            top = node; //Dich con tro top len nut moi
        }
        size++;
    }

    @Override
    public T pop()
    {
        if(top == null)
        {
            return null;
        }
        T value = top.value;
        Node<T> prev = top.prev;
        top.prev = null;
        top.value = null;
        top = prev;
        if(top == null)
        {
            bottom = null;
        }
        else{
            top.next = null;
        }
        size--;
        return value;
    }

    @Override
    public T peek()
    {
        if(top == null)
        {
            return null;
        }
        else{
            return top.value;
        }
    }

    @Override
    public T peekBottom()
    {
        if(bottom == null)
        {
            return null;
        }
        else{
            return bottom.value;
        }
    }

    @Override
    public T removeBottom()
    {
        if(bottom == null)
        {
            return null;
        }
        T value = bottom.value;
        Node<T> next = bottom.next;
        bottom.value = null;
        bottom.next = null;
        bottom = next;
        if(bottom == null)
        {
            top = null;
        }
        else{
            bottom.prev = null;
        }
        size--;
        return value;
    }

    @Override
    public boolean isEmpty()
    {
        return size == 0;
    }

    @Override
    public int size()
    {
        return size;
    }

    @Override
    public void clear()
    {
        top = null;
        bottom = null;
        size = 0;
    }

}
