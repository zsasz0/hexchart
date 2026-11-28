package main;

public final class App {
    public static void main(String[] args) {
        int code = new CompositionRoot().createCli().run(args);
        System.exit(code);
    }
}
