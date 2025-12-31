package ds;

import java.util.Comparator;
import java.util.Random;
import java.util.SortedSet;
import java.util.Collection;

/**
 * An indexed skip list which maintains a sorted order of 
 * generic objects either implementing the Comparable interface or with a provided Comparator.
 * 
 * Provides probabilistic log n operations for get, contains, insert, and
 * remove.
 * 
 * Can efficiently answer "Number of elements between this and this" type queries
 * while naturally condensing the space to only the relevant pieces of data.
 * 
 * A midpoint between a segment tree and an AVL tree.
 * 
@author Noah Pride
@see {@link java.util.SortedSet}
*/

public class SkipList<T> {
	private Random rng;
	private ListNode<T> root;
	private int sz;
	private int currHeight;
	private Comparator<T> comp;
	private static final int maxHeight = 32;
	
	private static class ListNode<T>{
		
		public int height;
		public T value;
		public ListNode<T>[] next;
		public int[] span;
		
		@SuppressWarnings("unchecked")
		public ListNode(int h, T val) {
			height = h;
			value = val;
			next = new ListNode[h];
			span = new int[h];
		}
	}
	
	/**
	 * Instantiate a new Skip List using the natural ordering of elements.
	 * 
	 * If your elements don't implement the {@link Comparable} interface this will cause many
	 * methods to throw {@link ClassCastException}.
	 * 
	 */
	
	public SkipList() {
		comp = (Comparator<T>) Comparator.naturalOrder();
		rng = new Random();
		root = new ListNode<T>(maxHeight, null);
		sz = 0;
		currHeight = 1;
	}
	
	/**
	 * Instantiate a new Skip List using a specific comparator to define ordering.
	 * @param cmp - A {@link Comparator} expecting 2 type T objects and returning an Integer.
	 */
	
	public SkipList(Comparator<T> cmp) {
		comp = cmp;
		rng = new Random();
		root = new ListNode<T>(maxHeight, null);
		sz = 0;
		currHeight = 1;
	}
	
	/**
	 * Instantiate a new skip list that will have a {@link Collection} as its initial elements.
	 * The elements will be ordered by their natural order. If the elements do not
	 * implement Comparable this will throw a {@link ClassCastException}
	 * @param toAdd
	 */
	public SkipList(Collection<T> toAdd) {
		comp = (Comparator<T>) Comparator.naturalOrder();
		rng = new Random();
		root = new ListNode<T>(maxHeight, null);
		sz = 0;
		currHeight = 1;
		
		toAdd.forEach((a) -> add(a));
	}
	
	/**
	 * Instantiate a new skip list using the same ordering as a specified {@link SortedSet}.
	 * @param toAdd
	 */
	public SkipList(SortedSet<T> toAdd) {
		comp = (Comparator<T>) toAdd.comparator();
		rng = new Random();
		root = new ListNode<T>(maxHeight, null);
		sz = 0;
		currHeight = 1;
		
		toAdd.forEach((a) -> add(a));
	}
	/**
	 * Adds element 'v' at the appropriate point in the list
	 * relative to the ordering defined by the objects .compareTo() method.
	 * If the element is null, this method throws an exception.
	 * 
	 * @param v
	 * @throws NullPointerException
	 * @throws ClassCastException when using natural ordering with elements that don't implement Comparable.
	 */
	
	public void add(T v) throws NullPointerException, ClassCastException{
		if (v == null) {
			throw new NullPointerException("Cannot insert null elements into list.");
		}
		
		int[] progress = new int[currHeight];
		ListNode<T>[] last = new ListNode[currHeight];
		
		// Traverse the list to find the insertion point
		for (int currH = currHeight - 1; currH > -1; currH--) {
			
			ListNode<T> curr = currH == currHeight - 1 ? root : last[currH + 1];
			if (currH != currHeight - 1) progress[currH] += progress[currH + 1];
			
			while (curr.span[currH] != 0 && curr.next[currH] != null && comp.compare(curr.next[currH].value, v) < 0) {
				progress[currH] += curr.span[currH];
				curr = curr.next[currH];
			}
			
			last[currH] = curr;
		}
		
		ListNode<T> nxt = last[0].next[0];
		
		// If the next node on the base level is already equal to v, return early
		if (nxt != null && comp.compare(v, nxt.value) == 0) return;
		
		int thisHeight = getHeight(v);
		
		/* When this node will create new levels in the list,
		prepare the levels by setting their spans to equal
		the size of the list before inserting the new node  */
		
		if (thisHeight > currHeight) {
			for (int i = currHeight + 1; i <= thisHeight; i++) {
				root.span[i - 1] = sz;
			}
			
			currHeight = thisHeight;
		}
		
		ListNode<T> toInsert = new ListNode<T>(thisHeight, v);
		for (int i = 0; i < thisHeight; i++) {
			
			int base = progress[0], pI = i >= progress.length ? 0 : progress[i];
			ListNode<T> prev = i >= progress.length ? root : last[i];
			
			// The new node splits prev.span[i] into two portions
			 
			int leftPortion = base - pI;
			int rightPortion = prev.span[i] - leftPortion;
			
			toInsert.next[i] = prev.next[i];
			toInsert.span[i] = rightPortion;
			
			prev.next[i] = toInsert;
			// prev.span[i] is now the left portion plus the new node.
			prev.span[i] = leftPortion + 1;
			
		}
		
		/* Finally, increment spans above the nodes top level
		which contain the node */
		for (int i = thisHeight; i < currHeight; i++) {
			if (last.length > i) last[i].span[i]++;
			else root.span[i]++;
		}
		
		sz++;
		
	}
	
	/**
	 * Removes element 'v' from the list if it exists.
	 * @param v
	 * @throws ClassCastException when using natural ordering of elements that don't implement {@link Comparable}
	 */
	public void remove(T v) throws ClassCastException{
		if (v == null) return;
		
		// Traverse the list starting at the top level
		ListNode<T>[] last = new ListNode[currHeight];
		last[currHeight - 1] = root;
		
		for (int i = currHeight - 1; i > -1; i--) {
			if (i < (currHeight - 1)) last[i] = last[i + 1];
			
			while (last[i].next[i] != null && comp.compare(last[i].next[i].value, v) < 0) {
				last[i] = last[i].next[i];
			}
		}
		
		ListNode<T> toRemove = last[0].next[0];
		
		if (toRemove == null || comp.compare(toRemove.value, v) != 0) return;
		
		// Remove the value from all the levels that it exists on.
		for (int i = 0; i < toRemove.height; i++) {
			ListNode<T> prev = last[i];
			ListNode<T> nxt = toRemove.next[i];
			
			prev.span[i]--;
			prev.span[i] += toRemove.span[i];
			prev.next[i] = nxt;
		}
		
		// Decrement the size of the spans which included the value.
		for (int i = toRemove.height; i < currHeight; i++) {
			last[i].span[i]--;
		}
		
		sz--;
		
		int h = currHeight - 1;
		
		// Decrement the maximum height when top level has no values.
		while (h > 0 && root.next[h] == null) {
			root.span[h] = 0;
			currHeight--;
			h--;
		}
	}
	
	/**
	 * Gets the element at index 'ind' if the index is within the
	 * range of valid indices. Otherwise throws an exception.
	 * 
	 * @param ind
	 * @return T - The element at index 'ind'
	 * @throws IndexOutOfBoundsException
	 */
	
	public T get(int ind) throws IndexOutOfBoundsException {
		if (ind < 0 || ind >= sz) {
			throw new IndexOutOfBoundsException("Index " + ind + " is out of the valid range of indices " + 0 + " to " + (sz - 1) + " inclusive.");
		}
		
		ListNode<T> prv = root;
		
		for (int i = currHeight - 1; i > -1; i--) {
			while (prv.next[i] != null && prv.span[i] <= ind) {
				ind -= prv.span[i];
				prv = prv.next[i];
			}
		}
		
		
		return prv.next[0].value;
	}
	
	
	/**
	 * Returns true if 'val' is found in the list, otherwise false.
	 * @param val
	 * @return True/False depending on if the element is found in the list.
	 */
	public boolean contains(T val) {
		if (getInd(val) == -1) return false;
		return true;
	}
	
	/**
	 * Finds the index of 'val' in the list and returns it.
	 * @param val
	 * @return An integer describing the 0-based index of the element if it exists in the list.
	 * Otherwise returns -1 when the element is not found.
	 */
	public int getInd(T val) {
		int i = -1;
		
		ListNode<T> curr = root;
		
		for (int h = currHeight - 1; h > -1; h--) {
			while (curr.next[h] != null && comp.compare(curr.next[h].value, val) < 0) {
				i += curr.span[h];
				curr = curr.next[h];
			}
		}
		
		if (curr != null && curr.next[0] != null && comp.compare(curr.next[0].value, val) == 0) return i + 1;
		else return -1;
	}
	
	private ListNode<T> floorNode(T val){
		
		ListNode<T> curr = root;
		
		for (int h = currHeight - 1; h > -1; h--) {
			while (curr.next[h] != null && comp.compare(curr.next[h].value, val) < 0) curr = curr.next[h];
		}
		
		return curr;
	}
	
	/**
	 * Returns the smallest element greater than or equal to 'val' if it exists in the Skip List.
	 * Otherwise, returns null.
	 * @param
	 * @return T
	 */
	
	public T ceiling(T val) {
		ListNode<T> f = floorNode(val);
		
		while (f != null && comp.compare(f.value, val) < 0) f = f.next[0];
		
		if (f == null) return null;
		
		return f.value;
	}
	
	/**
	 * Returns the largest element less than or equal to 'val' if it exists in the Skip List. 
	 * Otherwise, returns null.
	 * @param
	 * @return T
	 */
	
	public T floor(T val) {
		ListNode<T> f = floorNode(val);
		
		if (f.next[0] != null && comp.compare(f.next[0].value, val) == 0) f = f.next[0];
		
		if (f == null || f.equals(root) || comp.compare(f.value, val) >= 0) return null;
		
		return f.value;
	}
	
	/**
	 * Returns the largest element strictly less than 'val' if it exists in the Skip List.
	 * Otherwise, returns null.
	 * @param 
	 * @return T
	 */
	public T lower(T val) {
		ListNode<T> f = floorNode(val);
		
		if (f == null || f.equals(root) || comp.compare(f.value, val) >= 0) return null;
		
		return f.value;
	}
	
	/**
	 * Returns the smallest element strictly greater than 'val' if it exists in the Skip List.
	 * Otherwise, returns null.
	 * @param 
	 * @return T
	 */
	
	public T higher(T val) {
		ListNode<T> f = floorNode(val);
		
		while (f != null && comp.compare(f.value,  val) <= 0) f = f.next[0];
		
		if (f == null) return null;
		
		return f.value;
	}
	/**
	 * The number of elements in the Skip List.
	 * @return An int representing the number of elements in the list.
	 */
	public int size() {
		return sz;
	}
	
	/**
	 * Returns the string representation of the list - takes O(n).
	 * @return A String representing the current structure of the skip list. 
	 */
	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder();
		
		for (int cLev = 0; cLev < currHeight; cLev++) {
			sb.append("\n");
			sb.append("LEVEL : " + cLev);
			sb.append(" -> ");
			
			ListNode<T> trav = root;
			
			while (trav != null) {
				sb.append("{").append(trav.value).append(", ").append(trav.span[cLev]).append("}");
				if (trav.next[cLev] != null) sb.append("  -> ");
				trav = trav.next[cLev];
			}
		}
		
		return sb.toString();
	}
	
	/**
	 * Prints the string representation of the skip list to the console.
	 */
	public void print() {
		System.out.println(toString());
	}
	
	public Comparator<T> comparator(){
		return comp;
	}
	
	private int getHeight(T v) {
		int currLevel = 1;
		
		while (rng.nextBoolean() == true && currLevel < maxHeight) currLevel++;
		
		return currLevel;
	}

}
