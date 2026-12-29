package citynav.algorithms;

import java.util.NoSuchElementException;

/**
 * WRITTEN FROM SCRATCH (not taken from algs4).
 *
 * An indexed minimum priority queue implemented as a binary heap.
 * Each element is an integer index in [0, capacity) with a double key (priority).
 * Dijkstra's algorithm uses it to always pick the unvisited location with the
 * smallest known distance, and to lower that distance when a shorter path is found.
 *
 * Arrays used (heap is 1-based: the root is heap[1]):
 *   heap[pos]   = which index is stored at heap position pos
 *   pos[index]  = where index currently sits in the heap (-1 if not in the heap)
 *   keys[index] = priority of index
 *
 * Costs:  insert, delMin, decreaseKey  O(log n)
 *         contains, isEmpty, size      O(1)
 *         space                        O(capacity)
 */
public class IndexMinHeap {

    private final int capacity;
    private int n;                 // number of elements in the heap
    private final int[] heap;
    private final int[] pos;
    private final double[] keys;

    public IndexMinHeap(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity must be >= 0");
        this.capacity = capacity;
        this.heap = new int[capacity + 1];
        this.pos = new int[capacity];
        this.keys = new double[capacity];
        for (int i = 0; i < capacity; i++) pos[i] = -1;
    }

    public boolean isEmpty() {
        return n == 0;
    }

    public int size() {
        return n;
    }

    public boolean contains(int index) {
        validate(index);
        return pos[index] != -1;
    }

    /** Adds index with the given key. */
    public void insert(int index, double key) {
        validate(index);
        if (contains(index)) throw new IllegalArgumentException("index " + index + " is already in the heap");
        n++;
        heap[n] = index;
        pos[index] = n;
        keys[index] = key;
        swim(n);
    }

    /** Lowers the key of an index that is already in the heap. */
    public void decreaseKey(int index, double key) {
        validate(index);
        if (!contains(index)) throw new NoSuchElementException("index " + index + " is not in the heap");
        if (key > keys[index]) throw new IllegalArgumentException("new key is larger than the current key");
        keys[index] = key;
        swim(pos[index]);
    }

    /** Key of the smallest element. */
    public double minKey() {
        if (n == 0) throw new NoSuchElementException("heap is empty");
        return keys[heap[1]];
    }

    /** Removes the element with the smallest key and returns its index. */
    public int delMin() {
        if (n == 0) throw new NoSuchElementException("heap is empty");
        int min = heap[1];
        swap(1, n);
        n--;
        sink(1);
        pos[min] = -1;
        return min;
    }

    // ---------------------------------------------------------- heap helpers

    /** Move element at heap position k up while it is smaller than its parent. */
    private void swim(int k) {
        while (k > 1 && greater(k / 2, k)) {
            swap(k, k / 2);
            k = k / 2;
        }
    }

    /** Move element at heap position k down while it is larger than a child. */
    private void sink(int k) {
        while (2 * k <= n) {
            int child = 2 * k;
            if (child < n && greater(child, child + 1)) child++;   // pick the smaller child
            if (!greater(k, child)) break;
            swap(k, child);
            k = child;
        }
    }

    private boolean greater(int i, int j) {
        return keys[heap[i]] > keys[heap[j]];
    }

    private void swap(int i, int j) {
        int tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
        pos[heap[i]] = i;
        pos[heap[j]] = j;
    }

    private void validate(int index) {
        if (index < 0 || index >= capacity) {
            throw new IllegalArgumentException("index " + index + " out of range [0, " + capacity + ")");
        }
    }
}
