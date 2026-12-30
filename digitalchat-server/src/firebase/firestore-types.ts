import { Timestamp } from 'firebase-admin/firestore';

export const COLLECTIONS = {
  PUBLIC_PROFILES: 'public_profiles',
  USERS: 'users',
  ADMINS: 'admins',
  FRIENDSHIPS: 'friendships',
  CONVERSATIONS: 'conversations',
  MESSAGES: 'messages',
  POSTS: 'posts',
  COMMENTS: 'comments',
  CALLS: 'calls',
  AI_MESSAGES: 'ai_messages',
  QR_CODES: 'qr_codes',
  CONTACTS: 'contacts',
} as const;

export enum Gender {
  MALE = 'MALE',
  FEMALE = 'FEMALE',
  OTHER = 'OTHER',
}

export enum FriendshipStatus {
  PENDING = 'PENDING',
  ACCEPTED = 'ACCEPTED',
  DECLINED = 'DECLINED',
  BLOCKED = 'BLOCKED',
}

export enum ConversationType {
  USER = 'USER',
  GROUP = 'GROUP',
}

export enum MediaType {
  NONE = 'NONE',
  IMAGE = 'IMAGE',
  VIDEO = 'VIDEO',
  AUDIO = 'AUDIO',
  DOCUMENT = 'DOCUMENT',
}

export enum PrivacyLevel {
  PUBLIC = 'public',
  FRIENDS = 'friends',
  PRIVATE = 'private',
}

export enum CallType {
  AUDIO = 'AUDIO',
  VIDEO = 'VIDEO',
}

export enum CallStatus {
  RINGING = 'RINGING',
  CONNECTED = 'CONNECTED',
  DECLINED = 'DECLINED',
  MISSED = 'MISSED',
  ENDED = 'ENDED',
}

export enum UserRole {
  USER = 'USER',
  ADMIN = 'ADMIN',
}

export interface AuthenticatedUser {
  uid: string;
  sub: string;
  email?: string;
  emailVerified: boolean;
  name?: string;
  picture?: string;
  role: UserRole;
}

export function toIsoString(value: unknown): string | null {
  if (!value) return null;
  if (value instanceof Timestamp) return value.toDate().toISOString();
  if (value instanceof Date) return value.toISOString();
  if (typeof value === 'string') return value;
  if (
    typeof value === 'object' &&
    value !== null &&
    'toDate' in value &&
    typeof (value as { toDate?: unknown }).toDate === 'function'
  ) {
    return (value as { toDate: () => Date }).toDate().toISOString();
  }
  return null;
}

export function toDate(value: unknown): Date | null {
  if (!value) return null;
  if (value instanceof Timestamp) return value.toDate();
  if (value instanceof Date) return value;
  if (typeof value === 'string' || typeof value === 'number') {
    const parsed = new Date(value);
    return Number.isNaN(parsed.getTime()) ? null : parsed;
  }
  if (
    typeof value === 'object' &&
    value !== null &&
    'toDate' in value &&
    typeof (value as { toDate?: unknown }).toDate === 'function'
  ) {
    return (value as { toDate: () => Date }).toDate();
  }
  return null;
}

export function sanitizeDocId(raw: string): string {
  return raw.replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 128);
}

export function friendshipDocId(a: string, b: string): string {
  return a <= b ? `${a}_${b}` : `${b}_${a}`;
}
