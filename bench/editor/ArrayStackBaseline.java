package bench.editor;
public class ArrayStackBaseline {

    private String[] elements;
    private int top;

    public ArrayStackBaseline(int initialCapacity) {
        elements = new String[Math.max(1, initialCapacity)];
        top = 0;
    }

    public void push(String item) {
        if (top == elements.length) {
            String[] newArr = new String[elements.length * 2];
            for (int i = 0; i < elements.length; i++) {
                newArr[i] = elements[i];
            }
            elements = newArr;
        }
        elements[top] = item;
        top++;
    }

    public String pop() {
        if (top == 0) {
            return null;
        }
        top--;
        String item = elements[top];
        elements[top] = null; 
        return item;
    }

    public boolean isEmpty() {
        return top == 0;
    }

    public int size() {
        return top;
    }
}