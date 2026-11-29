package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 007 from the project working directory. */
public final class GovernmentBorrowingSpendingLauncher {
    private GovernmentBorrowingSpendingLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/government-borrowing-spending.xml"});
    }
}
