import { BadRequestException, Injectable } from '@nestjs/common';
import * as path from 'path';
import { v4 as uuidv4 } from 'uuid';
import { FirebaseService } from '../firebase/firebase.service';
import { FileMetadata } from './interfaces/file-metadata.interface';

const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
const ALLOWED_MIME_PREFIXES = ['image/', 'video/', 'audio/'];
const ALLOWED_DOC_MIMES = new Set([
  'application/pdf',
  'text/plain',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
  'application/vnd.ms-excel',
  'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  'application/vnd.ms-powerpoint',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation',
]);

@Injectable()
export class StorageService {
  constructor(private readonly firebase: FirebaseService) {}

  private assertSafePath(rawPath: string): string {
    const normalized = path.posix
      .normalize(rawPath.replace(/\\/g, '/'))
      .replace(/^\/+/, '');
    if (
      !normalized ||
      normalized.includes('..') ||
      normalized.startsWith('/') ||
      /[\0<>:"|?*]/.test(normalized)
    ) {
      throw new BadRequestException('Invalid storage path');
    }
    return normalized;
  }

  private assertAllowedMime(mimeType: string) {
    const isAllowed =
      ALLOWED_MIME_PREFIXES.some((prefix) => mimeType.startsWith(prefix)) ||
      ALLOWED_DOC_MIMES.has(mimeType);
    if (!isAllowed) {
      throw new BadRequestException(`Unsupported file type: ${mimeType}`);
    }
  }

  private formatFileSize(bytes: number): string {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB', 'TB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return `${parseFloat((bytes / Math.pow(k, i)).toFixed(2))} ${sizes[i]}`;
  }

  private getFileType(mimeType: string) {
    const type = mimeType.split('/')[0];
    return {
      isImage: type === 'image',
      isVideo: type === 'video',
      isAudio: type === 'audio',
      isDocument: ALLOWED_DOC_MIMES.has(mimeType),
    };
  }

  async uploadFiles(
    files: Express.Multer.File[],
    ownerUid: string,
    subPath = '',
  ): Promise<FileMetadata[]> {
    if (!files?.length) {
      throw new BadRequestException('No files provided');
    }

    const bucket = this.firebase.getBucket();
    const safePrefix = subPath
      ? this.assertSafePath(`users/${ownerUid}/${subPath}`)
      : this.assertSafePath(`users/${ownerUid}`);

    const results: FileMetadata[] = [];

    for (const file of files) {
      if (file.size > MAX_FILE_SIZE_BYTES) {
        throw new BadRequestException(
          `File ${file.originalname} exceeds maximum size of 10MB`,
        );
      }
      this.assertAllowedMime(file.mimetype);

      const ext = (file.originalname.split('.').pop() || 'bin')
        .replace(/[^a-zA-Z0-9]/g, '')
        .slice(0, 12);
      const fileName = `${uuidv4()}.${ext || 'bin'}`;
      const objectPath = `${safePrefix}/${fileName}`;

      const gcsFile = bucket.file(objectPath);
      await gcsFile.save(file.buffer, {
        contentType: file.mimetype,
        resumable: false,
        metadata: {
          cacheControl: 'public, max-age=31536000',
          metadata: { ownerUid, originalName: file.originalname },
        },
      });

      const [signedUrl] = await gcsFile.getSignedUrl({
        action: 'read',
        expires: Date.now() + 7 * 24 * 60 * 60 * 1000,
      });

      results.push({
        id: objectPath,
        originalName: file.originalname,
        fileName,
        mimeType: file.mimetype,
        size: file.size,
        sizeFormatted: this.formatFileSize(file.size),
        path: objectPath,
        url: signedUrl,
        bucketName: bucket.name,
        uploadedAt: new Date(),
        lastModified: new Date(),
        contentType: file.mimetype,
        extension: ext,
        metadata: {
          ...this.getFileType(file.mimetype),
          encoding: file.encoding,
        },
      });
    }

    return results;
  }

  async deleteFile(objectPath: string, ownerUid: string, isAdmin = false) {
    const safePath = this.assertSafePath(objectPath);
    if (!isAdmin && !safePath.startsWith(`users/${ownerUid}/`)) {
      throw new BadRequestException('Cannot delete another user file');
    }

    const bucket = this.firebase.getBucket();
    await bucket.file(safePath).delete({ ignoreNotFound: true });
    return { message: `File at ${safePath} deleted successfully` };
  }

  async deleteFiles(objectPaths: string[], ownerUid: string, isAdmin = false) {
    const safePaths = (objectPaths ?? []).map((p) => {
      const normalized = this.assertSafePath(p);
      if (!isAdmin && !normalized.startsWith(`users/${ownerUid}/`)) {
        throw new BadRequestException('Cannot delete another user file');
      }
      return normalized;
    });

    const bucket = this.firebase.getBucket();
    await Promise.all(
      safePaths.map((p) => bucket.file(p).delete({ ignoreNotFound: true })),
    );
    return { message: `${safePaths.length} files deleted successfully` };
  }
}
