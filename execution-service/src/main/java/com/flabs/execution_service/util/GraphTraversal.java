package com.flabs.execution_service.util;

import java.util.*;

public class GraphTraversal {

    private final int n;
    private final List<List<Integer>> adj;
    private final boolean[] visited;

    public GraphTraversal(int n) {
        this.n = n;
        this.adj = new ArrayList<>();
        this.visited = new boolean[n + 1];
        for (int i = 0; i <= n; i++) adj.add(new ArrayList<>());
    }

    public void addEdge(int u, int v) {
        adj.get(u).add(v);
        adj.get(v).add(u);
    }

    public void addDirectedEdge(int u, int v) {
        adj.get(u).add(v);
    }

    // O(V + E) — recorre todo el grafo incluyendo componentes desconexas
    public List<Integer> dfs() {
        List<Integer> order = new ArrayList<>();
        for (int i = 1; i <= n; i++)
            if (!visited[i]) dfsNode(i, order);
        return order;
    }

    private void dfsNode(int start, List<Integer> order) {
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            int u = stack.pop();
            if (visited[u]) continue;
            visited[u] = true;
            order.add(u);
            for (int v : adj.get(u))
                if (!visited[v]) stack.push(v);
        }
    }

    // O(V + E) — recorre todo el grafo incluyendo componentes desconexas
    public List<Integer> bfs() {
        Arrays.fill(visited, false);
        List<Integer> order = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            if (!visited[i]) {
                Queue<Integer> queue = new LinkedList<>();
                visited[i] = true;
                queue.add(i);
                while (!queue.isEmpty()) {
                    int u = queue.poll();
                    order.add(u);
                    for (int v : adj.get(u))
                        if (!visited[v]) { visited[v] = true; queue.add(v); }
                }
            }
        }
        return order;
    }

    public static void main(String[] args) {
        // Grafo con 6 nodos y 2 componentes desconexas
        GraphTraversal g = new GraphTraversal(6);
        g.addEdge(1, 2);
        g.addEdge(1, 3);
        g.addEdge(2, 4);
        g.addEdge(5, 6); // componente desconexo

        System.out.println("DFS: " + g.dfs()); // [1, 3, 2, 4, 5, 6]
        System.out.println("BFS: " + g.bfs()); // [1, 2, 3, 4, 5, 6]
    }
}
