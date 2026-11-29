package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs the Global Financial System model from the project working directory. */
public final class GlobalFinancialSystemLauncher {
    private GlobalFinancialSystemLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/global-financial-system.xml"});
    }
}
