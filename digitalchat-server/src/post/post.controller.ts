import {
  Body,
  Controller,
  Delete,
  Get,
  Param,
  Post,
  Request,
  UseGuards,
} from '@nestjs/common';
import { PostService } from './post.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import {
  AuthenticatedUser,
  PrivacyLevel,
  UserRole,
} from '../firebase/firestore-types';

@Controller('posts')
@UseGuards(AuthGuard)
export class PostController {
  constructor(private readonly postService: PostService) {}

  @Get()
  listFeed(@Request() req: { user: AuthenticatedUser }) {
    return this.postService.listFeed(req.user.uid);
  }

  @Post()
  create(
    @Request() req: { user: AuthenticatedUser },
    @Body() body: { content: string; privacyLevel?: PrivacyLevel },
  ) {
    return this.postService.createPost(
      req.user.uid,
      req.user.name || 'Digital Chat User',
      req.user.picture,
      body,
    );
  }

  @Post(':postId/like')
  toggleLike(
    @Param('postId') postId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.postService.toggleLike(postId, req.user.uid);
  }

  @Get(':postId/comments')
  listComments(
    @Param('postId') postId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.postService.listComments(postId, req.user.uid);
  }

  @Post(':postId/comments')
  addComment(
    @Param('postId') postId: string,
    @Request() req: { user: AuthenticatedUser },
    @Body('content') content: string,
  ) {
    return this.postService.addComment(
      postId,
      req.user.uid,
      req.user.name || 'Digital Chat User',
      req.user.picture,
      content,
    );
  }

  @Delete(':postId')
  remove(
    @Param('postId') postId: string,
    @Request() req: { user: AuthenticatedUser },
  ) {
    return this.postService.deletePost(
      postId,
      req.user.uid,
      req.user.role === UserRole.ADMIN,
    );
  }
}
