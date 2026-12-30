import { Body, Controller, Get, Post, Request, UseGuards } from '@nestjs/common';
import { ContactService, SyncContactItem } from './contact.service';
import { AuthGuard } from '../auth/guards/auth.guard';
import { AuthenticatedUser } from '../firebase/firestore-types';

@Controller('contacts')
@UseGuards(AuthGuard)
export class ContactController {
  constructor(private readonly contactService: ContactService) {}

  @Post('sync')
  syncContacts(
    @Request() req: { user: AuthenticatedUser },
    @Body('contacts') contacts: SyncContactItem[],
  ) {
    return this.contactService.syncContacts(req.user.uid, contacts);
  }

  @Get()
  getContacts(@Request() req: { user: AuthenticatedUser }) {
    return this.contactService.getContacts(req.user.uid);
  }
}
