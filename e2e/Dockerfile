# End-to-end tests. Not deployed; runs in the Docker network of the environment.
FROM mcr.microsoft.com/playwright:v1.66.0-noble@sha256:34fd38488e4367bb217f88795119f8f07eb2822ee8684d7f24d3430945319bbe
WORKDIR /e2e
COPY package.json package-lock.json ./
# --ignore-scripts: browsers are already in the image; no install scripts run.
RUN npm ci --no-audit --no-fund --ignore-scripts
COPY playwright.config.ts ./
COPY tests ./tests
# Run as the unprivileged user of the Playwright image.
USER pwuser
ENTRYPOINT ["./node_modules/.bin/playwright", "test"]
