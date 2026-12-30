import {
  Body,
  Controller,
  Delete,
  Param,
  Post,
  Request,
  UploadedFiles,
  UseGuards,
  UseInterceptors,
} from '@nestjs/common';
import { FilesInterceptor } from '@nestjs/platform-express';
import { StorageService } from './storage.service';
import { FileMetadata } from './interfaces/file-metadata.interface';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser, UserRole } from '../firebase/firestore-types';

@Controller('storage')
@UseGuards(AuthGuard)
export class StorageController {
  constructor(private readonly storageService: StorageService) {}

  @Post('upload')
  @UseInterceptors(FilesInterceptor('files'))
  async uploadFiles(
    @UploadedFiles() files: Express.Multer.File[],
    @Request() req: { user: AuthenticatedUser },
    @Body('path') path?: string,
  ): Promise<FileMetadata[]> {
    return this.storageService.uploadFiles(files, req.user.uid, path);
  }

  @Delete('delete/*filepath')
  async deleteFile(
    @Param('filepath') filePath: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.storageService.deleteFile(
      filePath,
      req.user.uid,
      req.user.role === UserRole.ADMIN,
    );
  }

  @Delete('delete-multiple')
  async deleteFiles(
    @Body('paths') paths: string[],
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.storageService.deleteFiles(
      paths,
      req.user.uid,
      req.user.role === UserRole.ADMIN,
    );
  }
}
