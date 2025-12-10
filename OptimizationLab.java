import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

record Laptop(String name, String cpu, String gpu, String ram, String storage, int price, int score) {
    public double getDensity() {
        return (double) score / price;
    }
}
record Result(int totalScore, int usedBudget, List<Laptop> items) {
    public Result() { this(0, 0, new ArrayList<>()); }
}

public class OptimizationLab {
    private static final int ITEM_LIMIT = 22; 

    public static void main(String[] args) {
        String namaFile = "laptop.txt";
        List<Laptop> allData = loadLaptopFromFile(namaFile);
        
        if (allData.isEmpty()) {
            System.out.println("ERROR: File laptop.txt kosong.");
            return;
        }

        int limit = Math.min(allData.size(), ITEM_LIMIT);
        List<Laptop> dataset = new ArrayList<>(allData.subList(0, limit));

        System.out.println("==========================================================================");
        System.out.println("   STUDI KOMPARASI: GREEDY VS BRUTE FORCE (KNAPSACK PROBLEM)");
        System.out.println("==========================================================================");
        System.out.println("Total Data Diproses: " + dataset.size() + " Laptop");
        System.out.println("(Dibatasi agar Brute Force dapat selesai dalam waktu wajar)");
        
        // Warm Up Java JVM
        solveGreedy(dataset, 10000000); 

        int[] skenarioBudget = {25_000_000, 50_000_000, 75_000_000};

        for (int budget : skenarioBudget) {
            System.out.println("\n##########################################################################");
            System.out.printf("   BUDGET PENGADAAN LAB: Rp %,d%n", budget);
            System.out.println("##########################################################################");

            // --- 1. RUN GREEDY ---
            long startG = System.nanoTime();
            Result resG = solveGreedy(dataset, budget);
            long endG = System.nanoTime();
            
            // --- 2. RUN BRUTE FORCE ---
            System.out.print(">> Sedang menghitung Brute Force... ");
            long startB = System.nanoTime();
            Result resB = solveBruteForce(dataset, budget, dataset.size());
            long endB = System.nanoTime();
            System.out.println("Selesai.");

            printComparisonTable(resG, (endG - startG), resB, (endB - startB), budget);

            System.out.println("\n   --- [A] REKOMENDASI ALGORITMA GREEDY (Cepat) ---");
            printDetailedReceipt(resG);

            System.out.println("\n   --- [B] REKOMENDASI ALGORITMA BRUTE FORCE (Optimal) ---");
            printDetailedReceipt(resB);
        }
    }

    private static void printDetailedReceipt(Result res) {
        if (res.items().isEmpty()) {
            System.out.println("       (Tidak ada barang yang dibeli)");
            return;
        }
        
        List<Laptop> struk = new ArrayList<>(res.items());
        struk.sort(Comparator.comparingInt(Laptop::price).reversed());

        System.out.println("       -------------------------------------------------------------------");
        System.out.printf("       | %-3s | %-30s | %-12s | %-6s |%n", "No", "Nama Perangkat", "Harga", "Skor");
        System.out.println("       -------------------------------------------------------------------");

        for (int i = 0; i < struk.size(); i++) {
            Laptop l = struk.get(i);
            System.out.printf("       | %-3d | %-30s | Rp %,9d | %-6d |%n", 
                (i + 1), truncate(l.name(), 30), l.price(), l.score());
        }
        System.out.println("       -------------------------------------------------------------------");
        System.out.printf("       TOTAL: Rp %,d  (Total Skor: %d)%n", res.usedBudget(), res.totalScore());
    }

    private static Result solveGreedy(List<Laptop> items, int budget) {
        List<Laptop> sortedList = new ArrayList<>(items);
        sortedList.sort(Comparator.comparingDouble(Laptop::getDensity).reversed());

        int currentBudget = 0;
        int totalScore = 0;
        List<Laptop> selectedItems = new ArrayList<>();

        for (Laptop l : sortedList) {
            if (currentBudget + l.price() <= budget) {
                currentBudget += l.price();
                totalScore += l.score();
                selectedItems.add(l);
            }
        }
        return new Result(totalScore, currentBudget, selectedItems);
    }

    private static Result solveBruteForce(List<Laptop> items, int capacity, int n) {
        if (n == 0 || capacity == 0) return new Result();

        Laptop item = items.get(n - 1);

        if (item.price() > capacity) {
            return solveBruteForce(items, capacity, n - 1);
        } else {
            Result resAmbil = solveBruteForce(items, capacity - item.price(), n - 1);
            int scoreAmbil = item.score() + resAmbil.totalScore();
            
            Result resLewati = solveBruteForce(items, capacity, n - 1);
            int scoreLewati = resLewati.totalScore();

            if (scoreAmbil > scoreLewati) {
                List<Laptop> newList = new ArrayList<>(resAmbil.items());
                newList.add(item);
                return new Result(scoreAmbil, resAmbil.usedBudget() + item.price(), newList);
            } else {
                return resLewati;
            }
        }
    }

    private static int calculateBenchmark(String cpu, String gpu, String ram, String storage) {
        int score = 0;
        String c = cpu.toLowerCase();
        String g = gpu.toLowerCase();
        
        if (g.contains("4090") || g.contains("4080")) score += 2500;
        else if (g.contains("4070") || g.contains("3080")) score += 1800;
        else if (g.contains("4060") || g.contains("3060")) score += 1200;
        else if (g.contains("3050") || g.contains("2050")) score += 700;
        else score += 200;
        if (ram.contains("32GB")) score += 600;
        else if (ram.contains("16GB")) score += 300;
        else score += 100;
        if (c.contains("i9") || c.contains("ryzen 9") || c.contains("m3")) score += 800;
        else if (c.contains("i7") || c.contains("ryzen 7")) score += 500;
        else if (c.contains("i5") || c.contains("ryzen 5")) score += 300;

        return score;
    }
    private static void printComparisonTable(Result g, long tG, Result b, long tB, int budget) {
        System.out.printf("| %-12s | %-10s | %-14s | %-14s | %-10s |%n", 
            "METODE", "SKOR", "TERPAKAI", "SISA DANA", "WAKTU");
        System.out.println("|--------------|------------|----------------|----------------|------------|");
        System.out.printf("| Greedy       | %-10d | %,14d | %,14d | %-8.4f ms |%n", 
            g.totalScore(), g.usedBudget(), (budget - g.usedBudget()), tG / 1_000_000.0);
        System.out.printf("| Brute Force  | %-10d | %,14d | %,14d | %-8.4f ms |%n", 
            b.totalScore(), b.usedBudget(), (budget - b.usedBudget()), tB / 1_000_000.0);
    }

    private static String truncate(String s, int len) {
        if (s.length() > len) return s.substring(0, len-3) + "...";
        return s;
    }

    private static List<Laptop> loadLaptopFromFile(String filename) {
        List<Laptop> list = new ArrayList<>();
        try {
            Scanner sc = new Scanner(new File(filename));
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) continue;
                if (!line.contains(",") && sc.hasNextLine()) line += " " + sc.nextLine().trim();
                String[] p = line.split(",");
                if (p.length >= 6) {
                    int price = Integer.parseInt(p[5].trim());
                    if (price < 100000) continue;
                    int score = calculateBenchmark(p[1], p[2], p[4], p[3]);
                    list.add(new Laptop(p[0].trim(), p[1], p[2], p[4], p[3], price, score));
                }
            }
            sc.close();
        } catch (Exception e) {}
        return list;
    }
}
