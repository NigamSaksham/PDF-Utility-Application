package com.saksham.pdftool;

import com.formdev.flatlaf.FlatDarkLaf;
import com.saksham.pdftool.ui.MainFrame;

public class Main {
    public static void main(String[] args) {
        try {
            FlatDarkLaf.setup();
        } catch (Exception e) {
            System.out.println("Failed to initialize FlatLaf");
        }

        new MainFrame();
    }
}