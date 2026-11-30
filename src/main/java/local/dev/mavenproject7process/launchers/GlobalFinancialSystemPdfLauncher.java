package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** NetBeans Run File: generates target/global-financial-system.pdf from the authoritative XML. */
public final class GlobalFinancialSystemPdfLauncher {
    private GlobalFinancialSystemPdfLauncher() { }
    public static void main(String[] args) {
        Main.main(new String[]{"examples/financial-system/global-financial-system.xml",
                "--pdf", "target/global-financial-system.pdf"});
    }
}
