package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 009 from the project working directory. */
public final class InternationalFinanceLauncher {
    private InternationalFinanceLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/international-finance.xml"});
    }
}
