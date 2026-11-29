package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 006 from the project working directory. */
public final class CentralBankOperationsLauncher {
    private CentralBankOperationsLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/central-bank-operations.xml"});
    }
}
