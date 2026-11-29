package local.dev.mavenproject7process.launchers;

import local.dev.mavenproject7process.Main;

/** Runs Financial Model 003 from the project working directory. */
public final class InterbankPaymentsLauncher {
    private InterbankPaymentsLauncher() {
    }

    public static void main(String[] args) {
        Main.main(new String[] {"examples/financial-system/interbank-payments.xml"});
    }
}
