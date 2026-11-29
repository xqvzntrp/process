package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 008 from the project working directory. */
public final class CapitalMarketsLauncher {
    private CapitalMarketsLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/capital-markets.xml"});
    }
}
