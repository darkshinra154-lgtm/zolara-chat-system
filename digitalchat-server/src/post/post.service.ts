import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { FieldValue } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import {
  COLLECTIONS,
  PrivacyLevel,
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class PostService {
  constructor(private readonly firebase: FirebaseService) {}

  async listFeed(userId: string) {
    const [publicSnap, mineSnap] = await Promise.all([
      this.firebase.db
        .collection(COLLECTIONS.POSTS)
        .where('privacyLevel', 'in', [PrivacyLevel.PUBLIC, PrivacyLevel.FRIENDS])
        .get(),
      this.firebase.db
        .collection(COLLECTIONS.POSTS)
        .where('authorId', '==', userId)
        .get(),
    ]);

    const merged = new Map<string, FirebaseFirestore.QueryDocumentSnapshot>();
    publicSnap.docs.forEach((d) => merged.set(d.id, d));
    mineSnap.docs.forEach((d) => merged.set(d.id, d));

    return Array.from(merged.values())
      .map((doc) => {
        const d = doc.data();
        return {
          id: doc.id,
          authorId: d.authorId,
          authorName: d.authorName,
          authorAvatarUrl: d.authorAvatarUrl ?? null,
          content: d.content,
          privacyLevel: d.privacyLevel,
          likeCount: Number(d.likeCount ?? 0),
          likedByUids: d.likedByUids ?? [],
          commentCount: Number(d.commentCount ?? 0),
          createdAt: toIsoString(d.createdAt),
          updatedAt: toIsoString(d.updatedAt),
        };
      })
      .sort((a, b) => (b.createdAt ?? '').localeCompare(a.createdAt ?? ''));
  }

  async createPost(
    authorId: string,
    authorName: string,
    authorAvatarUrl: string | undefined,
    payload: { content: string; privacyLevel?: PrivacyLevel },
  ) {
    const content = payload.content?.trim().slice(0, 2000);
    if (!content) throw new BadRequestException('Content is required');
    const privacyLevel = Object.values(PrivacyLevel).includes(
      payload.privacyLevel as PrivacyLevel,
    )
      ? (payload.privacyLevel as PrivacyLevel)
      : PrivacyLevel.PUBLIC;

    const ref = this.firebase.db.collection(COLLECTIONS.POSTS).doc();
    await ref.set({
      authorId,
      authorName: authorName.slice(0, 80),
      ...(authorAvatarUrl ? { authorAvatarUrl: authorAvatarUrl.slice(0, 1000) } : {}),
      content,
      privacyLevel,
      likeCount: 0,
      likedByUids: [],
      commentCount: 0,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { id: ref.id, authorId, content, privacyLevel };
  }

  async toggleLike(postId: string, userId: string) {
    const ref = this.firebase.db.collection(COLLECTIONS.POSTS).doc(postId);
    return this.firebase.db.runTransaction(async (tx) => {
      const snap = await tx.get(ref);
      if (!snap.exists) throw new NotFoundException('Post not found');
      const data = snap.data() ?? {};
      if (data.privacyLevel === PrivacyLevel.PRIVATE && data.authorId !== userId) {
        throw new ForbiddenException('Cannot like a private post');
      }
      const liked: string[] = Array.isArray(data.likedByUids)
        ? [...data.likedByUids]
        : [];
      const idx = liked.indexOf(userId);
      if (idx >= 0) liked.splice(idx, 1);
      else liked.push(userId);
      tx.update(ref, {
        likedByUids: liked,
        likeCount: liked.length,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { liked: idx < 0, likeCount: liked.length };
    });
  }

  async listComments(postId: string, userId: string) {
    const postSnap = await this.firebase.db
      .collection(COLLECTIONS.POSTS)
      .doc(postId)
      .get();
    if (!postSnap.exists) throw new NotFoundException('Post not found');
    const postData = postSnap.data() ?? {};
    if (
      postData.privacyLevel === PrivacyLevel.PRIVATE &&
      postData.authorId !== userId
    ) {
      throw new ForbiddenException('Private post');
    }

    const snap = await postSnap.ref.collection(COLLECTIONS.COMMENTS).get();
    return snap.docs
      .map((doc) => {
        const d = doc.data();
        return {
          id: doc.id,
          postId,
          authorId: d.authorId,
          authorName: d.authorName,
          authorAvatarUrl: d.authorAvatarUrl ?? null,
          content: d.content,
          createdAt: toIsoString(d.createdAt),
        };
      })
      .sort((a, b) => (a.createdAt ?? '').localeCompare(b.createdAt ?? ''));
  }

  async addComment(
    postId: string,
    authorId: string,
    authorName: string,
    authorAvatarUrl: string | undefined,
    content: string,
  ) {
    const clean = content?.trim().slice(0, 1000);
    if (!clean) throw new BadRequestException('Comment cannot be empty');

    const postRef = this.firebase.db.collection(COLLECTIONS.POSTS).doc(postId);
    const postSnap = await postRef.get();
    if (!postSnap.exists) throw new NotFoundException('Post not found');
    const postData = postSnap.data() ?? {};
    if (
      postData.privacyLevel === PrivacyLevel.PRIVATE &&
      postData.authorId !== authorId
    ) {
      throw new ForbiddenException('Private post');
    }

    const commentRef = postRef.collection(COLLECTIONS.COMMENTS).doc();
    const batch = this.firebase.db.batch();
    batch.set(commentRef, {
      postId,
      postPrivacyLevel: postData.privacyLevel,
      postAuthorId: postData.authorId,
      authorId,
      authorName: authorName.slice(0, 80),
      ...(authorAvatarUrl ? { authorAvatarUrl: authorAvatarUrl.slice(0, 1000) } : {}),
      content: clean,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    batch.update(postRef, {
      commentCount: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp(),
    });
    await batch.commit();
    return { id: commentRef.id, postId, content: clean };
  }

  async deletePost(postId: string, userId: string, isAdmin = false) {
    const ref = this.firebase.db.collection(COLLECTIONS.POSTS).doc(postId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Post not found');
    if (!isAdmin && snap.data()?.authorId !== userId) {
      throw new ForbiddenException('Only post author can delete this post');
    }
    await ref.delete();
    return { ok: true, id: postId };
  }
}
