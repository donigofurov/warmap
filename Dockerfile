FROM rust:1.85-alpine AS builder
RUN apk add --no-cache musl-dev gcc
WORKDIR /app/server-rs
COPY server-rs/Cargo.toml ./
RUN mkdir -p src && echo "fn main() {}" > src/main.rs && cargo build --release && rm -rf src
COPY server-rs/src ./src
RUN touch src/main.rs && cargo build --release

FROM alpine:3.21
RUN apk add --no-cache ca-certificates
WORKDIR /app
COPY --from=builder /app/server-rs/target/release/warmap-server /usr/local/bin/warmap-server
COPY docs/v3 ./docs/v3
ENV PORT=3000
ENV NODE_ENV=production
EXPOSE 3000
CMD ["warmap-server"]
