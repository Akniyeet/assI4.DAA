import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class TarjanSCC {
    private List<List<Integer>> graph;  // Adjacency list to store the graph
    private int[] dfn;                  // Discovery time of each vertex
    private int[] low;                  // Low link value of each vertex
    private boolean[] inStack;          // To track if the vertex is in the stack
    private Stack<Integer> stack;       // Stack to keep track of DFS path
    private List<List<Integer>> sccs;   // List to store all SCCs
    private int time;                   // Timer to assign discovery time
    private int[] sccId;                // Array to store SCC ID for each vertex

    // Counters for performance tracking
    public int dfsVisits = 0;          // Counter for DFS visits
    public int edgeCount = 0;          // Counter for edges processed
    public int topoSortCount = 0;      // Counter for topological sort vertices processed

    // Constructor
    public TarjanSCC(int vertices) {
        graph = new ArrayList<>();
        for (int i = 0; i < vertices; i++) {
            graph.add(new ArrayList<>());
        }
        dfn = new int[vertices];
        low = new int[vertices];
        inStack = new boolean[vertices];
        stack = new Stack<>();
        sccs = new ArrayList<>();
        time = 0;
        sccId = new int[vertices];  // Initialize sccId array
        Arrays.fill(dfn, -1);  // Initialize all vertices as unvisited
    }

    // Add an edge from u to v
    public void addEdge(int u, int v) {
        graph.get(u).add(v);
        edgeCount++;  // Increment edge counter
    }

    // Tarjan's Algorithm to find SCCs using DFS
    public void tarjan(int u) {
        dfsVisits++;  // Increment DFS visit counter
        dfn[u] = low[u] = time++;
        stack.push(u);
        inStack[u] = true;

        // Explore all neighbors (adjacent vertices)
        for (int v : graph.get(u)) {
            if (dfn[v] == -1) {  // If v is not visited yet
                tarjan(v);
                low[u] = Math.min(low[u], low[v]);
            } else if (inStack[v]) {  // If v is in the stack, it's part of the current SCC
                low[u] = Math.min(low[u], dfn[v]);
            }
        }

        // If u is the root of an SCC
        if (dfn[u] == low[u]) {
            List<Integer> scc = new ArrayList<>();
            while (true) {
                int v = stack.pop();
                inStack[v] = false;
                scc.add(v);
                sccId[v] = sccs.size();  // Assign SCC ID to each vertex in the SCC
                if (v == u) break;
            }
            sccs.add(scc);  // Add the SCC to the result list
        }
    }

    // Function to find all SCCs in the graph
    public List<List<Integer>> findSCCs() {
        for (int u = 0; u < graph.size(); u++) {
            if (dfn[u] == -1) {  // If u is not visited
                tarjan(u);
            }
        }
        return sccs;
    }

    // Function to build the Condensation Graph (DAG of components)
    public List<List<Integer>> buildCondensationGraph() {
        List<List<Integer>> condGraph = new ArrayList<>();
        for (int i = 0; i < sccs.size(); i++) {
            condGraph.add(new ArrayList<>());
        }

        // Add edges between SCCs in the condensation graph
        for (int u = 0; u < graph.size(); u++) {
            for (int v : graph.get(u)) {
                int sccU = sccId[u];  // SCC index for u
                int sccV = sccId[v];  // SCC index for v
                if (sccU != sccV) {   // Only add edges between different SCCs
                    condGraph.get(sccU).add(sccV);
                }
            }
        }

        return condGraph;
    }

    // Topological Sort using Kahn's Algorithm for the Condensation Graph
    public List<Integer> topologicalSort(List<List<Integer>> condGraph) {
        int[] inDegree = new int[condGraph.size()];

        // Calculate in-degree (number of incoming edges) for each vertex
        for (int i = 0; i < condGraph.size(); i++) {
            for (int v : condGraph.get(i)) {
                inDegree[v]++;
            }
        }

        Queue<Integer> queue = new LinkedList<>();

        // Add vertices with in-degree 0 to the queue
        for (int i = 0; i < condGraph.size(); i++) {
            if (inDegree[i] == 0) {
                queue.offer(i);
            }
        }

        List<Integer> topoOrder = new ArrayList<>();

        // Process vertices in topological order
        while (!queue.isEmpty()) {
            int u = queue.poll();
            topoSortCount++;  // Increment topological sort counter
            topoOrder.add(u);

            // Decrease the in-degree of neighbors
            for (int v : condGraph.get(u)) {
                if (--inDegree[v] == 0) {
                    queue.offer(v);
                }
            }
        }

        return topoOrder;
    }

    // Main function to read all JSON files from the resources/data folder and process them
    public static void main(String[] args) throws IOException {
        // Create an instance of TarjanSCC
        TarjanSCC tarjanSCC = new TarjanSCC(35);  // Adjust this value based on the dataset size

        // Define the list of JSON files to read (corrected paths)
        String[] jsonFiles = {
                "large1.json", "large2.json", "large3.json",
                "medium1.json", "medium2.json", "medium3.json",
                "small1.json", "small2.json", "small3.json"
        };

        // Process each JSON file
        for (String fileName : jsonFiles) {
            // Read the JSON file from resources
            InputStream inputStream = TarjanSCC.class.getClassLoader().getResourceAsStream(fileName);
            if (inputStream == null) {
                System.out.println("File not found: " + fileName);
                continue;  // Skip to the next file if not found
            }

            // Convert InputStream to String (file content)
            String content = new String(inputStream.readAllBytes());

            // Parse the JSON data
            JSONObject jsonObject = new JSONObject(content);
            JSONArray edges = jsonObject.getJSONArray("edges");
            int n = jsonObject.getInt("n");  // Number of vertices

            // Create a new TarjanSCC instance for each dataset
            TarjanSCC datasetTarjanSCC = new TarjanSCC(n);

            // Add edges to the graph
            for (int i = 0; i < edges.length(); i++) {
                JSONObject edge = edges.getJSONObject(i);
                int u = edge.getInt("u");
                int v = edge.getInt("v");
                datasetTarjanSCC.addEdge(u, v);
            }

            // Find the strongly connected components
            List<List<Integer>> sccs = datasetTarjanSCC.findSCCs();
            System.out.println("Strongly Connected Components for " + fileName + ":");
            for (List<Integer> scc : sccs) {
                System.out.println(scc);
            }

            // Build the condensation graph (DAG of SCCs)
            List<List<Integer>> condGraph = datasetTarjanSCC.buildCondensationGraph();

            // Perform topological sort on the condensation graph
            List<Integer> topoOrder = datasetTarjanSCC.topologicalSort(condGraph);
            System.out.println("Topological Sort of the Condensation Graph for " + fileName + ":");
            System.out.println(topoOrder);
        }

        // Output counters for DFS visits, edges processed, and topological sort count
        System.out.println("DFS Visits: " + tarjanSCC.dfsVisits);
        System.out.println("Edges Processed: " + tarjanSCC.edgeCount);
        System.out.println("Topological Sort Count: " + tarjanSCC.topoSortCount);
    }
}
