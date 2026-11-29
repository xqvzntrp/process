package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 005 from the project working directory. */
public final class BankCapitalLiquidityLauncher {
    private BankCapitalLiquidityLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/bank-capital-liquidity.xml"});
    }
}
