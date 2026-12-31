// External links from the API are only followed to GitHub (CLAUDE.md)
export function isGitHubUrl(url: string): boolean {
  return url.startsWith('https://github.com/')
}
