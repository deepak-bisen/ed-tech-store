# edtech

This project was generated using [Angular CLI](https://github.com/angular/angular-cli) version 21.2.10.

## Development server

To start a local development server, run:

```bash
ng serve
```

Once the server is running, open your browser and navigate to `http://localhost:4200/`. The application will automatically reload whenever you modify any of the source files.

## Code scaffolding

Angular CLI includes powerful code scaffolding tools. To generate a new component, run:

```bash
ng generate component component-name
```

For a complete list of available schematics (such as `components`, `directives`, or `pipes`), run:

```bash
ng generate --help
```

## Building

To build the project run:

```bash
ng build
```

This will compile your project and store the build artifacts in the `dist/` directory. By default, the production build optimizes your application for performance and speed.

## Running unit tests

To execute unit tests with the [Vitest](https://vitest.dev/) test runner, use the following command:

```bash
ng test
```

## Razorpay Test Mode checkout

After checkout creates an edtech order, the order confirmation offers **Pay Now**. The Angular app requests a payment order from the backend, loads Razorpay's hosted Checkout script only when needed, and submits the Checkout callback to the backend verification endpoint. The browser never calculates the payment amount or treats the Razorpay callback alone as proof of payment.

Configure the backend process with Razorpay **Test Mode** values using `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` as described in the backend README and repository `.env.example`. The backend returns its public Test Mode Key ID in the authenticated create-payment response; there is no separate Angular key setting, and the two secret values must never be added to frontend configuration. The UI refuses to open Checkout unless the returned public key uses the `rzp_test_` prefix.

Razorpay Standard Checkout presents UPI, cards, and netbanking when those methods are enabled for the Test Mode account. Payment status is shown as successful only after the backend verification response reports a captured payment and a paid edtech order; pending, failed, and cancelled attempts remain retryable where the backend permits.

## Running end-to-end tests

For end-to-end (e2e) testing, run:

```bash
ng e2e
```

Angular CLI does not come with an end-to-end testing framework by default. You can choose one that suits your needs.

## Additional Resources

For more information on using the Angular CLI, including detailed command references, visit the [Angular CLI Overview and Command Reference](https://angular.dev/tools/cli) page.
