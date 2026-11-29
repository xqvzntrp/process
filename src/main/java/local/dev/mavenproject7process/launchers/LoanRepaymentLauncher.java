package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 004 from the project working directory. */
public final class LoanRepaymentLauncher {
    private LoanRepaymentLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/loan-repayment.xml"});
    }
}
