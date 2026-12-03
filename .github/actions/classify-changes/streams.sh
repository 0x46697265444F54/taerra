# Sourced by the change classifier and the release notes generator.
affects_plugin() {
  case "$1" in
    # Ignore retired projects when generating notes across older commits.
    '' | *.md | branding/* | .github/* | mod/* | site/*) return 1 ;;
    *) return 0 ;;
  esac
}
