package com.filemanagement;

/**
 * Standard launcher class to bypass JavaFX module path restrictions
 * when launched directly from fat-jar or CLI.
 */
public class Main {
    public static void main(String[] args) {
        App.main(args);
    }
}
