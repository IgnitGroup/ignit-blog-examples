# ignit-blog-examples

Runnable code, infrastructure examples, and demos accompanying Ignit engineering blog posts.

## Articles

| Article | Code | Technologies | Verification |
| --- | --- | --- | --- |
| [Lambda Web Functions vs classic Lambda: we ran the benchmarks](https://ignit.group/blog/lambda-web-functions-vs-classic-lambda-we-ran-the-benchmarks) | [Code and instructions](articles/lambda-web-functions-vs-classic-lambda/) | TypeScript, Node.js, AWS Lambda, Lambda Web Functions, Hono, Express, Fastify | Local smoke test (`smoke.sh`) passed; deployment to AWS not re-tested in this repo. |
| [Multi-region databases on AWS](https://ignit.group/blog/multi-region-databases-on-aws) | [Code and instructions](articles/multi-region-databases-on-aws/) | Terraform, AWS, Aurora PostgreSQL, RDS MySQL | Local format/validation checks passed; current examples require AWS deployment tests. |
| [Recorded Android tests on your own hardware ](https://ignit.group/blog/recorded-android-tests-on-your-own-hardware) | [Code and instructions](articles/recorded-android-tests-on-your-own-hardware/) | Android, Kotlin, Jetpack Compose, Espresso, Python | Local validation passed. |

## Getting started

1. Choose an article from the catalog.
2. Open its README and select an example.
3. Review its prerequisites, costs and cleanup instructions before deploying.
4. Run commands from the selected example directory.

## Contributing

Found a problem with an example or have a suggestion? [Create an issue](https://github.com/IgnitGroup/ignit-blog-examples/issues/new). See [CONTRIBUTING.md](CONTRIBUTING.md) for reporting guidance. Code changes are maintained by the Ignit team.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE).
