# End-to-end tests. Not deployed; runs in the Docker network of the environment.
FROM mcr.microsoft.com/playwright:v1.65.2-noble@sha256:d25b33f3d4d72b7cdc149823ebe8ced8df5d9cd2ceb543cfc92e1bfac071d2e5
WORKDIR /e2e
COPY package.json package-lock.json ./
# --ignore-scripts: browsers are already in the image; no install scripts run.
RUN npm ci --no-audit --no-fund --ignore-scripts
COPY playwright.config.ts ./
COPY tests ./tests
# Run as the unprivileged user of the Playwright image.
USER pwuser
ENTRYPOINT ["./node_modules/.bin/playwright", "test"]
