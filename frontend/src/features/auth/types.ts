export type RefreshResponse = { accessToken: string; expiresIn: number }

export type UserResponse = {
  githubId: number
  username: string
  avatarUrl: string | null
  name: string | null
}
